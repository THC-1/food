package com.eatnow.backend.llmrecommendation.intent;

import com.eatnow.backend.config.RecommendationIntentProperties;
import com.eatnow.backend.llmrecommendation.config.LlmRecommendationProperties;
import com.eatnow.backend.llmrecommendation.service.LlmUserProfile;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OpenAiCompatibleRecommendationIntentAnalyzerTest {

    @Test
    void callsModelAndParsesStructuredIntentForFilteringAndVectorSearch() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        AtomicReference<String> requestMethod = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        server.createContext("/chat/completions", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] response = """
                    {
                      "choices": [
                        {
                          "message": {
                            "content": "{\\"minPrice\\":8,\\"maxPrice\\":18,\\"dietaryExclusions\\":[\\"\\u725b\\u8089\\"],\\"tasteHints\\":[\\"\\u6e05\\u6de1\\",\\"\\u70ed\\u6c64\\"],\\"foodTerms\\":[\\"\\u9e21\\u86cb\\u7fb9\\"],\\"spiceConstraint\\":\\"NOT_TOO_SPICY\\",\\"semanticQueryText\\":\\"\\u6e05\\u6de1 \\u70ed\\u6c64 \\u6613\\u6d88\\u5316\\"}"
                          }
                        }
                      ]
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream body = exchange.getResponseBody()) {
                body.write(response);
            }
        });
        server.start();

        try {
            LlmRecommendationProperties llmProperties = llmProperties();
            llmProperties.setBaseUrl("http://localhost:" + server.getAddress().getPort());
            RecommendationIntentParser fallbackParser = mock(RecommendationIntentParser.class);
            OpenAiCompatibleRecommendationIntentAnalyzer analyzer = new OpenAiCompatibleRecommendationIntentAnalyzer(
                    RestClient.builder(),
                    new ObjectMapper(),
                    llmProperties,
                    new RecommendationIntentProperties(),
                    fallbackParser
            );

            RecommendationIntent intent = analyzer.parse("\u6700\u8fd1\u80c3\u4e0d\u8212\u670d\uff0c\u5341\u516b\u4ee5\u5185\uff0c\u522b\u592a\u8fa3\uff0c\u4e0d\u5403\u725b\u8089");

            assertThat(requestMethod.get()).isEqualTo("POST");
            assertThat(authorization.get()).isEqualTo("Bearer test-key");
            assertThat(intent.getMinPrice()).isEqualByComparingTo(BigDecimal.valueOf(8));
            assertThat(intent.getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(18));
            assertThat(intent.getDietaryExclusions()).containsExactly("\u725b\u8089");
            assertThat(intent.getTasteHints()).containsExactly("\u6e05\u6de1", "\u70ed\u6c64");
            assertThat(intent.getFoodTerms()).containsExactly("\u9e21\u86cb\u7fb9");
            assertThat(intent.getSpiceConstraint()).isEqualTo(RecommendationIntent.SpiceConstraint.NOT_TOO_SPICY);
            assertThat(intent.getSemanticQueryText()).isEqualTo("\u6e05\u6de1 \u70ed\u6c64 \u6613\u6d88\u5316");
            verify(fallbackParser, never()).parse(org.mockito.ArgumentMatchers.anyString());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void fallsBackToRuleParserWhenModelConfigIsUnavailable() {
        LlmRecommendationProperties llmProperties = llmProperties();
        llmProperties.setApiKey("");
        RecommendationIntentParser fallbackParser = mock(RecommendationIntentParser.class);
        RecommendationIntent fallbackIntent = RecommendationIntent.builder()
                .maxPrice(BigDecimal.valueOf(20))
                .semanticQueryText("fallback query")
                .build();
        when(fallbackParser.parse("20\u4ee5\u5185")).thenReturn(fallbackIntent);
        OpenAiCompatibleRecommendationIntentAnalyzer analyzer = new OpenAiCompatibleRecommendationIntentAnalyzer(
                RestClient.builder(),
                new ObjectMapper(),
                llmProperties,
                new RecommendationIntentProperties(),
                fallbackParser
        );

        RecommendationIntent intent = analyzer.parse("20\u4ee5\u5185");

        assertThat(intent).isSameAs(fallbackIntent);
        verify(fallbackParser).parse("20\u4ee5\u5185");
    }

    @Test
    void contextualParseSendsConversationStateAndProfileToModel() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        AtomicReference<String> requestBody = new AtomicReference<>();
        server.createContext("/chat/completions", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = """
                    {
                      "choices": [
                        {
                          "message": {
                            "content": "{\\"minPrice\\":null,\\"maxPrice\\":null,\\"dietaryExclusions\\":[],\\"tasteHints\\":[\\"\\u6e05\\u6de1\\"],\\"foodTerms\\":[\\"\\u725b\\u8089\\"],\\"spiceConstraint\\":\\"NO_SPICY\\",\\"semanticQueryText\\":\\"\\u725b\\u8089 \\u6e05\\u6de1 \\u4e0d\\u8fa3\\"}"
                          }
                        }
                      ]
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream body = exchange.getResponseBody()) {
                body.write(response);
            }
        });
        server.start();

        try {
            LlmRecommendationProperties llmProperties = llmProperties();
            llmProperties.setBaseUrl("http://localhost:" + server.getAddress().getPort());
            RecommendationIntentParser fallbackParser = mock(RecommendationIntentParser.class);
            OpenAiCompatibleRecommendationIntentAnalyzer analyzer = new OpenAiCompatibleRecommendationIntentAnalyzer(
                    RestClient.builder(),
                    new ObjectMapper(),
                    llmProperties,
                    new RecommendationIntentProperties(),
                    fallbackParser
            );
            ConversationIntentState state = new ConversationIntentState();
            state.setSemanticQueryText("牛肉 清淡");
            state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("牛肉")));
            state.setTasteHints(new LinkedHashSet<>(List.of("清淡")));
            LlmUserProfile profile = LlmUserProfile.builder()
                    .summary("Taste preferences: 辣. Avoids: 香菜.")
                    .longTermMemory("用户之前常点辣口")
                    .shortTermMemory("本餐想吃牛肉")
                    .explicitTasteTags(new LinkedHashSet<>(List.of("辣")))
                    .avoidTags(new LinkedHashSet<>(List.of("香菜")))
                    .build();

            RecommendationIntent intent = analyzer.parse(
                    "只要不辣一种口味",
                    new ContextualRecommendationIntentAnalyzer.Context(
                            state,
                            profile,
                            List.of("user: 那就牛肉清淡一点", "assistant: 你想要辣的还是不辣的？"),
                            true
                    )
            );

            assertThat(requestBody.get()).contains("conversationIntentState");
            assertThat(requestBody.get()).contains("牛肉 清淡");
            assertThat(requestBody.get()).contains("profileSummary");
            assertThat(requestBody.get()).contains("用户之前常点辣口");
            assertThat(requestBody.get()).contains("recommendationRequested");
            assertThat(intent.getSpiceConstraint()).isEqualTo(RecommendationIntent.SpiceConstraint.NO_SPICY);
            assertThat(intent.getSemanticQueryText()).isEqualTo("牛肉 清淡 不辣");
        } finally {
            server.stop(0);
        }
    }

    private LlmRecommendationProperties llmProperties() {
        LlmRecommendationProperties properties = new LlmRecommendationProperties();
        properties.setEnabled(true);
        properties.setProvider("openai-compatible");
        properties.setBaseUrl("https://llm.test");
        properties.setApiKey("test-key");
        properties.setModel("intent-model");
        properties.setLlmTimeoutSeconds(1);
        return properties;
    }
}
