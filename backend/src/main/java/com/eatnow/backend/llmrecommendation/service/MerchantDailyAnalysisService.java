package com.eatnow.backend.llmrecommendation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eatnow.backend.common.enums.RoleCode;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.common.utils.SecurityUtils;
import com.eatnow.backend.llmrecommendation.config.LlmRecommendationProperties;
import com.eatnow.backend.llmrecommendation.dto.LlmRecommendationChatRequest;
import com.eatnow.backend.llmrecommendation.mongo.MongoRecommendationStore;
import com.eatnow.backend.llmrecommendation.vo.LlmRecommendationChatVo;
import com.eatnow.backend.llmrecommendation.vo.MerchantDailyAnalysisSnapshot;
import com.eatnow.backend.llmrecommendation.vo.MerchantDailyDishMetricVo;
import com.eatnow.backend.llmrecommendation.vo.MerchantDailyMetricsVo;
import com.eatnow.backend.merchant.entity.Merchant;
import com.eatnow.backend.merchant.mapper.MerchantMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MerchantDailyAnalysisService {

    public static final String ACTION_ANALYZE = "ANALYZE";

    private static final String APPLY_APPROVED = "APPROVED";
    private static final String STATUS_DISABLED = "DISABLED";
    private static final String PROVIDER_OPENAI = "openai";
    private static final String PROVIDER_OPENAI_COMPATIBLE = "openai-compatible";
    private static final int LIST_LIMIT = 5;

    private final LlmRecommendationProperties properties;
    private final MerchantMapper merchantMapper;
    private final ObjectProvider<MongoRecommendationStore> mongoStoreProvider;
    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;

    public LlmRecommendationChatVo analyzeToday(LlmRecommendationChatRequest request) {
        Merchant merchant = getCurrentMerchant();
        MerchantDailyAnalysisSnapshot mysqlSnapshot = buildMysqlSnapshot(merchant);
        MerchantDailyAnalysisSnapshot snapshot = saveAndLoadMongoSnapshot(mysqlSnapshot);
        AnalysisReply analysisReply = analyzeWithFallback(snapshot, request.getMessage());
        return LlmRecommendationChatVo.builder()
                .conversationId(normalizeConversationId(request.getConversationId()))
                .action(ACTION_ANALYZE)
                .reply(analysisReply.reply())
                .recommendations(List.of())
                .fallbackUsed(analysisReply.fallbackUsed())
                .fallbackReason(analysisReply.fallbackReason())
                .conversationSummary(buildConversationSummary(snapshot))
                .memoryUpdated(false)
                .profileUpdatedAt(snapshot.getGeneratedAt())
                .build();
    }

    private Merchant getCurrentMerchant() {
        SecurityUtils.requireRole(RoleCode.MERCHANT);
        Merchant merchant = merchantMapper.selectOne(
                new LambdaQueryWrapper<Merchant>()
                        .eq(Merchant::getUserId, SecurityUtils.getCurrentUserId())
                        .last("LIMIT 1")
        );
        if (merchant == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Merchant not found");
        }
        if (!APPLY_APPROVED.equals(merchant.getApplyStatus()) || STATUS_DISABLED.equals(merchant.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Merchant is not approved or is disabled");
        }
        return merchant;
    }

    private MerchantDailyAnalysisSnapshot buildMysqlSnapshot(Merchant merchant) {
        LocalDate reportDate = LocalDate.now();
        LocalDateTime startTime = reportDate.atStartOfDay();
        LocalDateTime endTime = reportDate.plusDays(1).atStartOfDay();

        MerchantDailyAnalysisSnapshot snapshot = new MerchantDailyAnalysisSnapshot();
        snapshot.setMerchantId(merchant.getId());
        snapshot.setUserId(merchant.getUserId());
        snapshot.setMerchantName(merchant.getName());
        snapshot.setReportDate(reportDate);
        snapshot.setGeneratedAt(LocalDateTime.now());
        snapshot.setOverview(merchantMapper.selectMerchantStatisticsOverview(merchant.getId()));
        snapshot.setDailyMetrics(Optional.ofNullable(merchantMapper.selectMerchantDailyMetrics(
                merchant.getId(),
                startTime,
                endTime
        )).orElseGet(MerchantDailyMetricsVo::new));
        snapshot.setPopularDishes(merchantMapper.selectMerchantPopularDishes(merchant.getId(), LIST_LIMIT));
        snapshot.setFeedbackDishes(merchantMapper.selectMerchantMostFeedbackDishes(merchant.getId(), LIST_LIMIT));
        snapshot.setDailyDishMetrics(merchantMapper.selectMerchantDailyDishMetrics(merchant.getId(), startTime, endTime, LIST_LIMIT));
        snapshot.setReviewSamples(merchantMapper.selectMerchantDailyReviewSamples(merchant.getId(), startTime, endTime, LIST_LIMIT));
        snapshot.setFeedbackSamples(merchantMapper.selectMerchantDailyFeedbackSamples(merchant.getId(), startTime, endTime, LIST_LIMIT));
        return snapshot;
    }

    private MerchantDailyAnalysisSnapshot saveAndLoadMongoSnapshot(MerchantDailyAnalysisSnapshot snapshot) {
        Optional<MongoRecommendationStore> store = getMongoStore();
        if (store.isEmpty()) {
            return snapshot;
        }
        try {
            store.get().saveMerchantDailyReport(snapshot);
            return store.get()
                    .findMerchantDailyReport(snapshot.getMerchantId(), snapshot.getReportDate())
                    .map(MongoRecommendationStore.MerchantDailyReportDocument::getSnapshot)
                    .orElse(snapshot);
        } catch (RuntimeException exception) {
            log.warn("Mongo merchant daily report save/read failed, analysis continues from MySQL snapshot", exception);
            return snapshot;
        }
    }

    private AnalysisReply analyzeWithFallback(MerchantDailyAnalysisSnapshot snapshot, String userMessage) {
        String fallbackReply = buildLocalAnalysis(snapshot);
        if (!properties.isEnabled()) {
            return new AnalysisReply(fallbackReply, true, "LLM recommendation module is disabled, used local merchant analysis.");
        }
        if (!isOpenAiCompatibleProvider() || !hasLlmConfig()) {
            return new AnalysisReply(fallbackReply, true, "LLM provider is not configured for merchant analysis, used local merchant analysis.");
        }
        try {
            return new AnalysisReply(callLlm(snapshot, userMessage), false, null);
        } catch (RuntimeException exception) {
            log.warn("LLM merchant daily analysis failed, fallback to local analysis", exception);
            return new AnalysisReply(fallbackReply, true, "LLM merchant analysis failed, used local merchant analysis.");
        }
    }

    private String callLlm(MerchantDailyAnalysisSnapshot snapshot, String userMessage) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("temperature", 0.2);
        body.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt()),
                Map.of("role", "user", "content", buildUserPrompt(snapshot, userMessage))
        ));

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(properties.getLlmTimeoutSeconds());
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);

        String responseBody = restClientBuilder.baseUrl(trimTrailingSlash(properties.getBaseUrl()))
                .requestFactory(requestFactory)
                .build()
                .post()
                .uri("/chat/completions")
                .header("Authorization", "Bearer " + properties.getApiKey())
                .body(body)
                .retrieve()
                .body(String.class);
        if (!StringUtils.hasText(responseBody)) {
            throw new IllegalStateException("LLM returned empty response");
        }
        try {
            JsonNode content = objectMapper.readTree(responseBody).path("choices").path(0).path("message").path("content");
            if (!content.isTextual() || !StringUtils.hasText(content.asText())) {
                throw new IllegalStateException("LLM response does not contain message content");
            }
            return content.asText().trim();
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("LLM response is not valid JSON", exception);
        }
    }

    private String systemPrompt() {
        return """
                你是EatNow校园美食平台的商户运营分析助手，根据当日的经营数据快照为商户提供简洁、可落地的运营分析。

                【数据使用规则】
                - 仅使用提供的JSON快照中的数据。
                - 快照中的 viewCount、favoriteCount、reviewCount、score 为平台累计计数器。以 today 前缀的字段（如 todayReviewCount、todayOrderCount）才是今日增量。
                - todayTotalPayAmount 为今日实收金额（已支付订单），todayDiscountAmount 为今日优惠减免总额。
                - 引用数据时要具体（如"今日成交5单、实收128元"），不要含糊（如"有一些订单"）。

                【输出格式：四大板块】
                1. 今日概况——用数据概括今日经营状态。优先使用今日增量（订单、成交额、评价、反馈、收藏、想吃、抽签命中），如今日无任何增量则说明"今日暂无新增互动"并引导关注存量数据。

                2. 亮点——指出今日表现最好的方面。可以是某道菜互动集中、好评增多、收藏增长、成交单量突出、或抽签命中率高。没有明显亮点就直说"今日数据平稳，暂无特别突出的亮点"。

                3. 风险——指出需要警惕的问题。如差评或投诉反馈、某道菜负面反馈集中、互动数据骤降、订单取消率偏高、待处理反馈积压。没有明显风险就说"今日暂无明显风险信号"。

                4. 明日建议——给出可执行的改进方向。聚焦在：回复待处理反馈、保持高评分和热销菜品稳定在售、利用推荐位强化曝光、根据用户反馈微调菜品、对销量好的菜品备足库存。

                【语气要求】
                简洁专业，客观克制——不过度乐观也不渲染焦虑。建议必须可落地（如"建议优先回复2条待处理反馈"），不要写空泛的口号（如"提高服务质量"）。
                """;
    }

    private String buildUserPrompt(MerchantDailyAnalysisSnapshot snapshot, String userMessage) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("merchantQuestion", userMessage);
        payload.put("snapshot", snapshot);
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize merchant analysis prompt", exception);
        }
    }

    private String buildLocalAnalysis(MerchantDailyAnalysisSnapshot snapshot) {
        MerchantDailyMetricsVo metrics = Optional.ofNullable(snapshot.getDailyMetrics()).orElseGet(MerchantDailyMetricsVo::new);
        MerchantDailyDishMetricVo topDish = first(snapshot.getDailyDishMetrics());
        String topDishText = topDish == null || dailyDishActivity(topDish) == 0
                ? "今日暂无明显单品爆点，可先关注累计热门菜品的稳定上架。"
                : String.format("今日互动较集中在「%s」，评价、反馈、想吃和抽签命中合计 %d 次，下单 %d 次。",
                topDish.getDishName(), dailyDishActivity(topDish), intValue(topDish.getTodayOrderCount()));
        String riskText = intValue(metrics.getTotalPendingFeedbackCount()) > 0
                ? String.format("当前还有 %d 条待处理反馈，建议优先回复并记录改进。", intValue(metrics.getTotalPendingFeedbackCount()))
                : "暂无待处理反馈，继续保持评价和反馈响应速度。";
        String revenueText = intValue(metrics.getTodayOrderCount()) > 0
                ? String.format("今日订单 %d 单，实收 ¥%.2f。",
                intValue(metrics.getTodayOrderCount()), doubleValue(metrics.getTodayTotalPayAmount()))
                : "今日暂无订单。";
        if (intValue(metrics.getTodayFeedbackCount()) == 0 && intValue(metrics.getTodayReviewCount()) == 0
                && intValue(metrics.getTodayFavoriteCount()) == 0 && intValue(metrics.getTodayWantEatCount()) == 0
                && intValue(metrics.getTodayLotteryCount()) == 0 && intValue(metrics.getTodayOrderCount()) == 0) {
            topDishText = "今日暂无新增互动和订单数据，本次分析以存量菜品和待处理反馈为主。";
            revenueText = "";
        }
        return String.format("""
                        今日概况：%s新增评价 %d 条，新增反馈 %d 条，新增收藏 %d 次，想吃 %d 次，抽签命中 %d 次。
                        亮点：%s
                        风险：%s
                        明日建议：优先处理待处理反馈，保持高评分和高互动菜品在售，并用今日推荐位强化曝光。
                        """,
                revenueText,
                intValue(metrics.getTodayReviewCount()),
                intValue(metrics.getTodayFeedbackCount()),
                intValue(metrics.getTodayFavoriteCount()),
                intValue(metrics.getTodayWantEatCount()),
                intValue(metrics.getTodayLotteryCount()),
                topDishText,
                riskText
        ).trim();
    }

    private MerchantDailyDishMetricVo first(List<MerchantDailyDishMetricVo> dishes) {
        return dishes == null || dishes.isEmpty() ? null : dishes.get(0);
    }

    private int dailyDishActivity(MerchantDailyDishMetricVo dish) {
        return intValue(dish.getTodayReviewCount())
                + intValue(dish.getTodayFeedbackCount())
                + intValue(dish.getTodayFavoriteCount())
                + intValue(dish.getTodayWantEatCount())
                + intValue(dish.getTodayLotteryCount())
                + intValue(dish.getTodayOrderCount());
    }

    private Optional<MongoRecommendationStore> getMongoStore() {
        if (!properties.isMongoEnabled()) {
            return Optional.empty();
        }
        return Optional.ofNullable(mongoStoreProvider.getIfAvailable());
    }

    private boolean isOpenAiCompatibleProvider() {
        String provider = properties.getProvider() == null ? "" : properties.getProvider().trim().toLowerCase();
        return PROVIDER_OPENAI.equals(provider) || PROVIDER_OPENAI_COMPATIBLE.equals(provider);
    }

    private boolean hasLlmConfig() {
        return StringUtils.hasText(properties.getBaseUrl())
                && StringUtils.hasText(properties.getApiKey())
                && StringUtils.hasText(properties.getModel());
    }

    private int intValue(Integer value) {
        return value == null ? 0 : value;
    }

    private double doubleValue(BigDecimal value) {
        return value == null ? 0.0 : value.doubleValue();
    }

    private String normalizeConversationId(String conversationId) {
        if (!StringUtils.hasText(conversationId)) {
            return UUID.randomUUID().toString();
        }
        return conversationId.trim();
    }

    private String buildConversationSummary(MerchantDailyAnalysisSnapshot snapshot) {
        return snapshot.getReportDate() + " merchant daily analysis for " + snapshot.getMerchantName();
    }

    private String trimTrailingSlash(String baseUrl) {
        String trimmed = baseUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private record AnalysisReply(String reply, boolean fallbackUsed, String fallbackReason) {
    }
}
