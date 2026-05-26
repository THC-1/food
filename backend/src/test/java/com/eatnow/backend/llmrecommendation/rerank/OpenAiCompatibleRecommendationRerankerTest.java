package com.eatnow.backend.llmrecommendation.rerank;

import com.eatnow.backend.llmrecommendation.config.LlmRecommendationProperties;
import com.eatnow.backend.llmrecommendation.service.LlmUserProfile;
import com.eatnow.backend.llmrecommendation.vo.LlmCandidateDishVo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiCompatibleRecommendationRerankerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OpenAiCompatibleRecommendationReranker reranker = new OpenAiCompatibleRecommendationReranker(
            RestClient.builder(),
            objectMapper,
            new LlmRecommendationProperties()
    );

    @Test
    void promptIncludesVectorMetadataOnlyWhenCandidateHasSemanticSignal() throws Exception {
        LlmCandidateDishVo vectorCandidate = dish(1L, "soup");
        vectorCandidate.setVectorScore(0.91);
        vectorCandidate.setSemanticMatchText("light warm soup");
        LlmCandidateDishVo localCandidate = dish(2L, "rice");

        String prompt = buildUserPrompt(new RecommendationReranker.RerankRequest(
                "recommend light soup",
                LlmUserProfile.builder().userId(1L).role("STUDENT").build(),
                Collections.emptyList(),
                List.of(vectorCandidate, localCandidate),
                2,
                true
        ));
        JsonNode candidates = objectMapper.readTree(prompt).path("candidates");

        assertThat(candidates.path(0).path("vectorScore").asDouble()).isEqualTo(0.91);
        assertThat(candidates.path(0).path("semanticMatchText").asText()).isEqualTo("light warm soup");
        assertThat(candidates.path(1).has("vectorScore")).isFalse();
        assertThat(candidates.path(1).has("semanticMatchText")).isFalse();
    }

    @Test
    void systemPromptKeepsLlmInsideHardFilteredCandidateSet() throws Exception {
        String systemPrompt = systemPrompt();

        assertThat(systemPrompt).contains("硬性过滤");
        assertThat(systemPrompt).contains("严禁以任何理由反过来修改");
        assertThat(systemPrompt).contains("严禁编造菜品");
    }

    @Test
    void promptMarksExplicitMatchCandidates() throws Exception {
        LlmCandidateDishVo explicit = dish(1L, "\u8c6a\u5927\u5927\u9e21\u6392");

        String prompt = buildUserPrompt(new RecommendationReranker.RerankRequest(
                "\u9e21\u6392",
                null,
                List.of(),
                List.of(explicit),
                1,
                true,
                java.util.Set.of(1L)
        ));
        JsonNode candidates = objectMapper.readTree(prompt).path("candidates");

        assertThat(candidates.path(0).path("explicitMatch").asBoolean()).isTrue();
    }

    @Test
    void parserFallbackPrioritizesExplicitMatchWhenModelOmitsItems() throws Exception {
        LlmCandidateDishVo explicit = dish(1L, "\u8c6a\u5927\u5927\u9e21\u6392");
        explicit.setSoftScore(0.1);
        LlmCandidateDishVo higherScore = dish(2L, "\u9999\u8fa3\u9e21\u817f\u996d");
        higherScore.setSoftScore(0.9);

        RecommendationReranker.RerankResult result = parseModelResult(
                """
                        {"action":"RECOMMEND","reply":"ok","items":[],"memory":{}}
                        """,
                new RecommendationReranker.RerankRequest(
                        "\u9e21\u6392",
                        null,
                        List.of(),
                        List.of(higherScore, explicit),
                        1,
                        true,
                        java.util.Set.of(1L)
                )
        );

        assertThat(result.rankedCandidates()).extracting(LlmCandidateDishVo::getDishId).containsExactly(1L);
    }

    private String buildUserPrompt(RecommendationReranker.RerankRequest request) throws Exception {
        Method method = OpenAiCompatibleRecommendationReranker.class.getDeclaredMethod(
                "buildUserPrompt",
                RecommendationReranker.RerankRequest.class
        );
        method.setAccessible(true);
        return (String) method.invoke(reranker, request);
    }

    private RecommendationReranker.RerankResult parseModelResult(
            String content,
            RecommendationReranker.RerankRequest request
    ) throws Exception {
        Method method = OpenAiCompatibleRecommendationReranker.class.getDeclaredMethod(
                "parseModelResult",
                String.class,
                RecommendationReranker.RerankRequest.class
        );
        method.setAccessible(true);
        return (RecommendationReranker.RerankResult) method.invoke(reranker, content, request);
    }

    private String systemPrompt() throws Exception {
        Method method = OpenAiCompatibleRecommendationReranker.class.getDeclaredMethod("systemPrompt");
        method.setAccessible(true);
        return (String) method.invoke(reranker);
    }

    private LlmCandidateDishVo dish(Long dishId, String name) {
        LlmCandidateDishVo dish = new LlmCandidateDishVo();
        dish.setDishId(dishId);
        dish.setName(name);
        dish.setPrice(BigDecimal.valueOf(15));
        dish.setScore(BigDecimal.valueOf(4.5));
        dish.setSoftScore(0.75);
        return dish;
    }
}
