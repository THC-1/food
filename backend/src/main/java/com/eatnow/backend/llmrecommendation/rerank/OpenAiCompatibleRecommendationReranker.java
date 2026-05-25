package com.eatnow.backend.llmrecommendation.rerank;

import com.eatnow.backend.llmrecommendation.config.LlmRecommendationProperties;
import com.eatnow.backend.llmrecommendation.vo.LlmCandidateDishVo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class OpenAiCompatibleRecommendationReranker {

    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;
    private final LlmRecommendationProperties properties;

    public RecommendationReranker.RerankResult rerank(RecommendationReranker.RerankRequest request) {
        validateConfig();
        String content = callModel(request);
        return parseModelResult(content, request);
    }

    private void validateConfig() {
        if (!StringUtils.hasText(properties.getBaseUrl())) {
            throw new IllegalStateException("LLM baseUrl is not configured");
        }
        if (!StringUtils.hasText(properties.getApiKey())) {
            throw new IllegalStateException("LLM apiKey is not configured");
        }
        if (!StringUtils.hasText(properties.getModel())) {
            throw new IllegalStateException("LLM model is not configured");
        }
    }

    private String callModel(RecommendationReranker.RerankRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("temperature", 0.2);
        body.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt()),
                Map.of("role", "user", "content", buildUserPrompt(request))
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
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (!content.isTextual() || !StringUtils.hasText(content.asText())) {
                throw new IllegalStateException("LLM response does not contain message content");
            }
            return content.asText();
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("LLM response is not valid JSON", exception);
        }
    }

    private RecommendationReranker.RerankResult parseModelResult(
            String content,
            RecommendationReranker.RerankRequest request
    ) {
        JsonNode root;
        try {
            root = objectMapper.readTree(stripJsonFence(content));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("LLM content is not valid rerank JSON", exception);
        }

        String action = normalizeAction(root.path("action").isTextual() ? root.path("action").asText() : null, request);
        String reply = root.path("reply").isTextual()
                ? root.path("reply").asText()
                : defaultReply(action);
        MemoryPayload memory = parseMemory(root.path("memory"));
        if (LocalRecommendationReranker.ACTION_ASK.equals(action)) {
            return new RecommendationReranker.RerankResult(
                    LocalRecommendationReranker.ACTION_ASK,
                    reply,
                    List.of(),
                    Map.of(),
                    memory.conversationSummary(),
                    memory.longTermMemory(),
                    memory.shortTermMemory(),
                    false,
                    null,
                    memory.foodTerms()
            );
        }

        Map<Long, LlmCandidateDishVo> candidateMap = new LinkedHashMap<>();
        for (LlmCandidateDishVo candidate : request.candidates()) {
            candidateMap.put(candidate.getDishId(), candidate);
        }

        List<LlmCandidateDishVo> ranked = new ArrayList<>();
        Map<Long, String> reasons = new LinkedHashMap<>();
        Set<Long> usedIds = new LinkedHashSet<>();
        JsonNode items = root.path("items");
        if (!items.isArray()) {
            throw new IllegalStateException("LLM rerank JSON must contain items array");
        }
        for (JsonNode item : items) {
            Long dishId = item.path("dishId").canConvertToLong() ? item.path("dishId").asLong() : null;
            if (dishId == null || usedIds.contains(dishId) || !candidateMap.containsKey(dishId)) {
                continue;
            }
            LlmCandidateDishVo candidate = candidateMap.get(dishId);
            ranked.add(candidate);
            usedIds.add(dishId);
            String reason = item.path("reason").isTextual() ? item.path("reason").asText() : null;
            reasons.put(dishId, StringUtils.hasText(reason)
                    ? reason
                    : "\u004c\u004c\u004d\u7ed3\u5408\u4f60\u7684\u8f93\u5165\u548c\u5019\u9009\u83dc\u54c1\u4fe1\u606f\u8fdb\u884c\u4e86\u7cbe\u6392\u63a8\u8350\u3002");
            if (ranked.size() >= request.limit()) {
                break;
            }
        }

        request.candidates().stream()
                .filter(candidate -> !usedIds.contains(candidate.getDishId()))
                .filter(candidate -> request.explicitMatchDishIds().contains(candidate.getDishId()))
                .sorted(Comparator
                        .comparingDouble(LlmCandidateDishVo::getSoftScore).reversed()
                        .thenComparing(candidate -> candidate.getScore() == null ? BigDecimal.ZERO : candidate.getScore(), Comparator.reverseOrder()))
                .limit(Math.max(0, request.limit() - ranked.size()))
                .forEach(candidate -> {
                    ranked.add(candidate);
                    reasons.put(candidate.getDishId(), "LLM未覆盖该候选，已按本地精排补齐。");
                });

        if (ranked.isEmpty()) {
            throw new IllegalStateException("LLM did not return usable dish ids");
        }
        return new RecommendationReranker.RerankResult(
                LocalRecommendationReranker.ACTION_RECOMMEND,
                reply,
                ranked,
                reasons,
                memory.conversationSummary(),
                memory.longTermMemory(),
                memory.shortTermMemory(),
                false,
                null,
                memory.foodTerms()
        );
    }

    private String systemPrompt() {
        return """
                你是EatNow校园美食平台的智能菜品推荐助手，根据已筛选的候选菜品和用户画像做出推荐决策，并用自然的中文与用户对话。

                【两种工作模式】
                1. recommendationRequested 为 false → 用户还在表达需求阶段。action 必须为 "ASK"，回复一句简短的追问来进一步了解偏好（口味轻重、预算范围、分量大小等），items 返回空数组。不要直接推荐菜品。
                2. recommendationRequested 为 true → 用户期望获得推荐结果。action 为 "RECOMMEND"，从候选列表中精选菜品推荐。

                【候选菜品的重要说明】
                - 所有候选菜品已由后端完成硬性过滤（价格区间、忌口排除、商户/窗口/食堂范围、在售状态、清真/素食等饮食限制）、向量语义检索、本地多维度评分（偏好匹配度×0.35 + 评分质量×0.20 + 热度×0.15 + 价格适配×0.10 + 新鲜度×0.10 + 向量相似度×0.10），以及多样性采样。
                - 你不需要质疑这些过滤结果，严禁以任何理由反过来修改价格、可用性、饮食限制、商户、窗口或食堂等硬性过滤条件。
                - 严禁编造菜品、商户、价格、评分、标签或任何不在候选列表中的信息。
                - 候选菜品的 vectorScore 和 semanticMatchText 字段反映了与用户需求的语义匹配程度，softScore 是综合加权得分，均可作为排序参考。

                【推荐排序优先级】
                1. 用户意图匹配度（参考 softScore 和 vectorScore）
                2. 品类多样性（最终推荐的菜品必须尽量分布在不同菜品类别中，避免全是一个品类）
                3. 价格与用户预算的契合度
                4. 菜品质量（评分高低、评价数量）
                5. 用户长期偏好和历史行为

                【推荐理由的写法】
                - 每条理由必须针对具体菜品的特点来写，结合标签、评分、价格、语义匹配信息
                - 语言自然口语化，像朋友推荐一样，10-20字即可
                - 好例子："清淡暖胃，评分高，适合你今天的状态" / "酸辣开胃，价格实惠，很下饭"
                - 坏例子："综合你的偏好推荐" / "系统推荐" / "根据数据分析得出"

                【记忆管理】
                推荐完成后更新 memory 三个字段：
                - conversationSummary：一句话总结本轮用户的关注点（如"用户偏好清淡汤类，预算15元以内"）
                - longTermMemory：记录用户长期、跨餐次的口味偏好和忌口（仅当本轮暴露了新信息才更新，否则沿用原值不要改动）
                - shortTermMemory：记录用户当前这一餐的临时状态和需求（如"今天胃不舒服想喝热汤""赶时间要出餐快的"）

                返回严格JSON，不要带markdown代码块标记：
                {"action":"ASK|RECOMMEND","reply":"简短的中文回复","items":[{"dishId":123,"reason":"简短的推荐理由"}],"memory":{"conversationSummary":"一句话摘要","longTermMemory":"长期口味记忆","shortTermMemory":"当前临时状态"},"foodTerms":["炒饭","酸辣粉"]}

                新增【食物术语提取】：
                - 从用户消息中提取具体菜品名称填入foodTerms字符串数组
                - 只提取具体的菜品名（如"炒饭""酸辣粉""鸡排饭""番茄鸡蛋面"）
                - 不提取口味描述（辣、清淡、酸甜）——口味由系统单独处理
                - 不提取食材名称（鸡肉、牛肉）——除非用户明确用它指代菜品
                - 不提取泛指词汇（汤、面、饭）——只提取具体的完整菜名
                - 用户没有提到具体食物时返回空数组[]
                - ASK和RECOMMEND模式下都要提取
                """;
    }

    private String buildUserPrompt(RecommendationReranker.RerankRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("message", request.message());
        payload.put("profileSummary", request.profile() == null ? null : request.profile().getSummary());
        payload.put("longTermMemory", request.profile() == null ? null : request.profile().getLongTermMemory());
        payload.put("shortTermMemory", request.profile() == null ? null : request.profile().getShortTermMemory());
        payload.put("favoriteDishNames", request.profile() == null ? List.of() : request.profile().getFavoriteDishNames());
        payload.put("eatenDishNames", request.profile() == null ? List.of() : request.profile().getEatenDishNames());
        payload.put("highRatedDishNames", request.profile() == null ? List.of() : request.profile().getHighRatedDishNames());
        payload.put("conversationHistory", request.conversationHistory());
        payload.put("limit", request.limit());
        payload.put("recommendationRequested", request.recommendationRequested());
        payload.put("candidates", request.candidates().stream()
                .map(candidate -> candidatePayload(candidate, request.explicitMatchDishIds()))
                .toList());
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize LLM rerank prompt", exception);
        }
    }

    private Map<String, Object> candidatePayload(LlmCandidateDishVo candidate, Set<Long> explicitMatchDishIds) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("dishId", candidate.getDishId());
        payload.put("name", candidate.getName());
        payload.put("description", candidate.getDescription());
        payload.put("price", candidate.getPrice());
        payload.put("score", candidate.getScore());
        payload.put("categoryId", candidate.getCategoryId());
        payload.put("categoryName", candidate.getCategoryName());
        payload.put("canteenName", candidate.getCanteenName());
        payload.put("stallName", candidate.getStallName());
        payload.put("merchantName", candidate.getMerchantName());
        payload.put("tags", candidate.getTags());
        payload.put("softScore", candidate.getSoftScore());
        payload.put("explicitMatch", explicitMatchDishIds.contains(candidate.getDishId()));
        if (candidate.getVectorScore() != null) {
            payload.put("vectorScore", candidate.getVectorScore());
        }
        if (StringUtils.hasText(candidate.getSemanticMatchText())) {
            payload.put("semanticMatchText", candidate.getSemanticMatchText());
        }
        payload.put("currentRecommendReason", candidate.getCurrentRecommendReason());
        return payload;
    }

    private String normalizeAction(String action, RecommendationReranker.RerankRequest request) {
        if (!request.recommendationRequested()) {
            return LocalRecommendationReranker.ACTION_ASK;
        }
        if (LocalRecommendationReranker.ACTION_ASK.equalsIgnoreCase(action)) {
            return LocalRecommendationReranker.ACTION_ASK;
        }
        return LocalRecommendationReranker.ACTION_RECOMMEND;
    }

    private String defaultReply(String action) {
        if (LocalRecommendationReranker.ACTION_ASK.equals(action)) {
            return "你更想吃什么口味，预算大概多少？";
        }
        return "我按你的要求整理了这几道。";
    }

    private MemoryPayload parseMemory(JsonNode memory) {
        if (memory == null || !memory.isObject()) {
            return new MemoryPayload(null, null, null, List.of());
        }
        return new MemoryPayload(
                textOrNull(memory.path("conversationSummary")),
                textOrNull(memory.path("longTermMemory")),
                textOrNull(memory.path("shortTermMemory")),
                parseFoodTerms(memory.path("foodTerms"))
        );
    }

    private List<String> parseFoodTerms(JsonNode foodTermsNode) {
        if (foodTermsNode == null || !foodTermsNode.isArray()) {
            return List.of();
        }
        List<String> terms = new ArrayList<>();
        for (JsonNode termNode : foodTermsNode) {
            if (termNode.isTextual()) {
                String term = termNode.asText().trim();
                if (!term.isEmpty()) {
                    terms.add(term);
                }
            }
        }
        return terms;
    }

    private String textOrNull(JsonNode node) {
        if (node == null || !node.isTextual() || !StringUtils.hasText(node.asText())) {
            return null;
        }
        return node.asText().trim();
    }

    private String stripJsonFence(String content) {
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed;
    }

    private String trimTrailingSlash(String baseUrl) {
        String trimmed = baseUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private String categoryKey(LlmCandidateDishVo candidate) {
        if (candidate.getCategoryId() != null) {
            return "id:" + candidate.getCategoryId();
        }
        if (StringUtils.hasText(candidate.getCategoryName())) {
            return "name:" + candidate.getCategoryName();
        }
        return "dish:" + candidate.getDishId();
    }

    private record MemoryPayload(String conversationSummary, String longTermMemory, String shortTermMemory, List<String> foodTerms) {
    }
}
