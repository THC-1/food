package com.eatnow.backend.llmrecommendation.intent;

import com.eatnow.backend.config.RecommendationIntentProperties;
import com.eatnow.backend.llmrecommendation.config.LlmRecommendationProperties;
import com.eatnow.backend.llmrecommendation.service.LlmUserProfile;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Primary
@Component
@RequiredArgsConstructor
@Slf4j
public class OpenAiCompatibleRecommendationIntentAnalyzer implements ContextualRecommendationIntentAnalyzer {

    private static final String PROVIDER_OPENAI = "openai";
    private static final String PROVIDER_OPENAI_COMPATIBLE = "openai-compatible";

    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;
    private final LlmRecommendationProperties llmProperties;
    private final RecommendationIntentProperties intentProperties;
    private final RecommendationIntentParser fallbackParser;

    @Override
    public RecommendationIntent parse(String message) {
        return parse(message, null);
    }

    @Override
    public RecommendationIntent parse(String message, Context context) {
        if (!shouldUseModel()) {
            return fallbackParser.parse(message);
        }
        try {
            RecommendationIntent intent = parseModelContent(callModel(message, context), message);
            if (!StringUtils.hasText(intent.getSemanticQueryText())) {
                intent.setSemanticQueryText(normalizeMessage(message));
            }
            return intent;
        } catch (RuntimeException exception) {
            log.warn("LLM intent analysis failed, falling back to rule parser", exception);
            return fallbackParser.parse(message);
        }
    }

    private boolean shouldUseModel() {
        String provider = llmProperties.getProvider() == null
                ? ""
                : llmProperties.getProvider().trim().toLowerCase();
        return llmProperties.isEnabled()
                && intentProperties.isSemanticQueryRewriteEnabled()
                && (PROVIDER_OPENAI.equals(provider) || PROVIDER_OPENAI_COMPATIBLE.equals(provider))
                && StringUtils.hasText(llmProperties.getBaseUrl())
                && StringUtils.hasText(llmProperties.getApiKey())
                && StringUtils.hasText(llmProperties.getModel());
    }

    private String callModel(String message, Context context) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", llmProperties.getModel());
        body.put("temperature", 0.0);
        body.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt()),
                Map.of("role", "user", "content", buildUserPrompt(message, context))
        ));

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(llmProperties.getLlmTimeoutSeconds());
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);

        String responseBody = restClientBuilder.baseUrl(trimTrailingSlash(llmProperties.getBaseUrl()))
                .requestFactory(requestFactory)
                .build()
                .post()
                .uri("/chat/completions")
                .header("Authorization", "Bearer " + llmProperties.getApiKey())
                .body(body)
                .retrieve()
                .body(String.class);
        if (!StringUtils.hasText(responseBody)) {
            throw new IllegalStateException("LLM returned empty intent analysis response");
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (!content.isTextual() || !StringUtils.hasText(content.asText())) {
                throw new IllegalStateException("LLM intent response does not contain message content");
            }
            return content.asText();
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("LLM intent response is not valid JSON", exception);
        }
    }

    RecommendationIntent parseModelContent(String content, String originalMessage) {
        JsonNode root;
        try {
            root = objectMapper.readTree(stripJsonFence(content));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("LLM intent content is not valid JSON", exception);
        }
        return RecommendationIntent.builder()
                .minPrice(decimalOrNull(root.path("minPrice")))
                .maxPrice(decimalOrNull(root.path("maxPrice")))
                .dietaryExclusions(textSet(root.path("dietaryExclusions")))
                .tasteHints(textSet(root.path("tasteHints")))
                .foodTerms(textSet(root.path("foodTerms")))
                .spiceConstraint(spiceConstraintOrNull(root.path("spiceConstraint")))
                .semanticQueryText(textOrFallback(root.path("semanticQueryText"), originalMessage))
                .build();
    }

    private String systemPrompt() {
        return """
                你是EatNow校园美食平台的搜索意图分析器，在数据库筛选和向量语义检索之前，从用户消息中提取结构化的搜索意图。

                输出严格的JSON，格式如下：
                {"minPrice":数字或null,"maxPrice":数字或null,"dietaryExclusions":["排除项"],"tasteHints":["口味偏好"],"foodTerms":["具体菜品名"],"spiceConstraint":"NO_SPICY|NOT_TOO_SPICY|null","semanticQueryText":"精简的中文检索语句"}

                分析规则：
                1. 仅当用户明确表达时才提取硬性筛选条件。泛泛的偏好描述（如"便宜一点""不要太贵"）不应转为具体的价格数字过滤。
                2. dietaryExclusions 是用户明确不想吃的食材、品类或菜品特征（如"不要香菜""不吃猪肉""别放花生"）。注意区分普通口味偏好和硬性排除；"不吃辣""不要辣""不辣"这类明确否定辣味的表达必须通过 spiceConstraint 表达。
                3. tasteHints 记录用户提到的口味方向和饮食需求（如"清淡""开胃""热乎""高蛋白""酸甜""下饭""养胃"），用于后续评分加权，不是硬性排除。
                4. foodTerms 只记录用户明确提到的具体菜品名（如"炒饭""酸辣粉""鸡排饭""番茄鸡蛋面"）。不要把"辣""清淡""便宜""贵"这类口味或价格词放进去，也不要把"鸡肉""牛肉"这类食材放进去，除非用户明确把它当菜品名使用。
                5. spiceConstraint 取值规则：明确不吃辣、不要辣、不辣、只要不辣 → "NO_SPICY"；可以微辣但不能太辣 → "NOT_TOO_SPICY"；未提及或反而想吃辣 → null。
                6. semanticQueryText 是最关键字段。将用户的自然语言需求改写成适合向量嵌入检索的紧凑中文查询语句：
                   - 去除寒暄和冗余表达，保留核心语义
                   - 将隐含需求显式化（如"胃不舒服"→补充"清淡 养胃 易消化 热汤"，"没胃口"→补充"开胃 酸辣 下饭"）
                   - 保留预算意向关键词（如"便宜""15元以内""实惠"）
                   - 控制在30字以内，用空格分隔关键概念
                7. 严禁编造任何食堂、菜品、商户或标签ID。
                8. 如果用户消息不包含明确的饮食需求信息，所有数值/数组字段返回空值（null或[]），semanticQueryText 使用原消息原文。
                9. 当输入包含 conversationIntentState、conversationHistory 或用户画像时，必须基于上下文输出“本轮最终有效意图”，而不是只解析当前一句话。当前用户明确否定、修正或收窄条件时，当前消息优先覆盖旧会话和长期记忆。
                """;
    }

    private String buildUserPrompt(String message, Context context) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("message", normalizeMessage(message));
        if (context != null) {
            payload.put("recommendationRequested", context.recommendationRequested());
            payload.put("conversationHistory", context.conversationHistory());
            payload.put("conversationIntentState", intentStatePayload(context.conversationIntentState()));
            payload.put("profileSummary", profileSummary(context.profile()));
            payload.put("longTermMemory", context.profile() == null ? null : context.profile().getLongTermMemory());
            payload.put("shortTermMemory", context.profile() == null ? null : context.profile().getShortTermMemory());
            payload.put("profileTasteTags", context.profile() == null ? List.of() : safeList(context.profile().getExplicitTasteTags()));
            payload.put("profileAvoidTags", context.profile() == null ? List.of() : safeList(context.profile().getAvoidTags()));
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize intent analysis prompt", exception);
        }
    }

    private Map<String, Object> intentStatePayload(ConversationIntentState state) {
        if (state == null) {
            return Map.of();
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("semanticQueryText", state.getSemanticQueryText());
        payload.put("explicitFoodTerms", safeList(state.getExplicitFoodTerms()));
        payload.put("tasteHints", safeList(state.getTasteHints()));
        if (state.getPendingConfirmation() != null) {
            payload.put("pendingConfirmation", Map.of(
                    "type", state.getPendingConfirmation().getType(),
                    "text", state.getPendingConfirmation().getText(),
                    "sourceQuery", state.getPendingConfirmation().getSourceQuery()
            ));
        }
        return payload;
    }

    private String profileSummary(LlmUserProfile profile) {
        return profile == null ? null : profile.getSummary();
    }

    private List<String> safeList(Set<String> values) {
        return values == null ? List.of() : values.stream()
                .filter(StringUtils::hasText)
                .toList();
    }

    private BigDecimal decimalOrNull(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isNumber()) {
            return node.decimalValue();
        }
        if (node.isTextual() && StringUtils.hasText(node.asText())) {
            try {
                return new BigDecimal(node.asText().trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Set<String> textSet(JsonNode node) {
        Set<String> values = new LinkedHashSet<>();
        if (node == null || !node.isArray()) {
            return values;
        }
        for (JsonNode item : node) {
            if (item.isTextual() && StringUtils.hasText(item.asText())) {
                values.add(item.asText().trim());
            }
        }
        return values;
    }

    private RecommendationIntent.SpiceConstraint spiceConstraintOrNull(JsonNode node) {
        if (node == null || !node.isTextual() || !StringUtils.hasText(node.asText())) {
            return null;
        }
        String value = node.asText().trim();
        if ("NO_SPICY".equalsIgnoreCase(value) || "不辣".equals(value) || "不要辣".equals(value)) {
            return RecommendationIntent.SpiceConstraint.NO_SPICY;
        }
        if ("NOT_TOO_SPICY".equalsIgnoreCase(value) || "少辣".equals(value) || "别太辣".equals(value)) {
            return RecommendationIntent.SpiceConstraint.NOT_TOO_SPICY;
        }
        return null;
    }

    private String textOrFallback(JsonNode node, String originalMessage) {
        if (node != null && node.isTextual() && StringUtils.hasText(node.asText())) {
            return node.asText().trim().replaceAll("\\s+", " ");
        }
        return normalizeMessage(originalMessage);
    }

    private String stripJsonFence(String content) {
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed;
    }

    private String normalizeMessage(String message) {
        return message == null ? "" : message.trim().replaceAll("\\s+", " ");
    }

    private String trimTrailingSlash(String baseUrl) {
        String trimmed = baseUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
