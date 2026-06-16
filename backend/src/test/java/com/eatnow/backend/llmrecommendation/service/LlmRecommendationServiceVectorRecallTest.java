package com.eatnow.backend.llmrecommendation.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.eatnow.backend.auth.security.AuthenticatedUser;
import com.eatnow.backend.common.enums.RoleCode;
import com.eatnow.backend.config.VectorProperties;
import com.eatnow.backend.llmrecommendation.config.LlmRecommendationProperties;
import com.eatnow.backend.llmrecommendation.dto.LlmRecommendationChatRequest;
import com.eatnow.backend.llmrecommendation.intent.ConversationIntentMerger;
import com.eatnow.backend.llmrecommendation.intent.ConversationIntentState;
import com.eatnow.backend.llmrecommendation.intent.ContextualRecommendationIntentAnalyzer;
import com.eatnow.backend.llmrecommendation.intent.RecommendationIntent;
import com.eatnow.backend.llmrecommendation.intent.RecommendationIntentAnalyzer;
import com.eatnow.backend.llmrecommendation.intent.RecommendationIntentParser;
import com.eatnow.backend.llmrecommendation.intent.UserPreferenceMerger;
import com.eatnow.backend.llmrecommendation.mapper.LlmRecommendationMapper;
import com.eatnow.backend.llmrecommendation.mongo.MongoRecommendationStore;
import com.eatnow.backend.llmrecommendation.rerank.LocalRecommendationReranker;
import com.eatnow.backend.llmrecommendation.rerank.RecommendationReranker;
import com.eatnow.backend.llmrecommendation.vo.LlmCandidateDishVo;
import com.eatnow.backend.llmrecommendation.vo.LlmRecommendationChatVo;
import com.eatnow.backend.llmrecommendation.vo.LlmRecommendationItemVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LlmRecommendationServiceVectorRecallTest {

    private final LlmRecommendationMapper mapper = mock(LlmRecommendationMapper.class);
    private final LlmRecommendationProfileService profileService = mock(LlmRecommendationProfileService.class);
    private final LlmRecommendationScoringService scoringService = new LlmRecommendationScoringService();
    private final LlmRecommendationDiversitySampler diversitySampler = new LlmRecommendationDiversitySampler();
    private final RecommendationIntentParser intentParser = mock(RecommendationIntentParser.class);
    private final UserPreferenceMerger preferenceMerger = mock(UserPreferenceMerger.class);
    private final DishCandidateFilterService candidateFilterService = mock(DishCandidateFilterService.class);
    private final VectorDishRecallService vectorRecallService = mock(VectorDishRecallService.class);
    private final CapturingReranker reranker = new CapturingReranker();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void vectorEnabledUsesSqlAllowedIdsThenVectorRecallAndKeepsVectorScores() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        LlmUserProfile profile = profile();
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("light soup")
                .build();
        RecommendationIntent mergedIntent = parsedIntent.toBuilder()
                .maxPrice(BigDecimal.valueOf(20))
                .build();
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile);
        when(intentParser.parse("\u63a8\u8350 light soup")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(parsedIntent, profile)).thenReturn(mergedIntent);
        when(candidateFilterService.selectAllowedDishIds(any(), eq(mergedIntent), eq(500)))
                .thenReturn(List.of(3L, 7L, 9L));
        when(vectorRecallService.recallWithDiagnostics("light soup", List.of(3L, 7L, 9L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(7L, 0.92),
                        new VectorDishRecallService.RecalledDish(3L, 0.81)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(7L, 3L, 9L)))
                .thenReturn(List.of(dish(3L), dish(9L), dish(7L)));
        when(mapper.selectPopularCandidateDishes(anyInt())).thenReturn(List.of());
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        LlmRecommendationChatVo response = service.dishChat(request("\u63a8\u8350 light soup"));

        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getDishId)
                .startsWith(7L, 3L);
        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getVectorScore)
                .startsWith(0.92, 0.81);
        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getSemanticMatchText)
                .startsWith("light soup", "light soup");
        assertThat(response.getRecommendations())
                .extracting(item -> item.getDishId())
                .containsExactly(7L, 3L);
        assertThat(response.getVectorRecallUsed()).isTrue();
        assertThat(response.getVectorFallbackUsed()).isFalse();
        verify(mapper, never()).selectAvailableCandidateDishes(any(), anyInt());
    }

    @Test
    void vectorEnabledUsesVectorFilteredCandidateLimitForAllowedIds() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        vectorProperties.setFilteredCandidateLimit(500);
        LlmUserProfile profile = profile();
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("hidden high match")
                .build();
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile);
        when(intentParser.parse("hidden high match")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(parsedIntent, profile)).thenReturn(parsedIntent);
        when(candidateFilterService.selectAllowedDishIds(any(), eq(parsedIntent), eq(500)))
                .thenReturn(List.of(3L, 7L, 300L));
        when(vectorRecallService.recallWithDiagnostics("hidden high match", List.of(3L, 7L, 300L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(300L, 0.96)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(300L, 3L, 7L)))
                .thenReturn(List.of(dish(3L), dish(7L), dish(300L)));
        when(mapper.selectPopularCandidateDishes(anyInt())).thenReturn(List.of());
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        LlmRecommendationChatVo response = service.dishChat(request("hidden high match"));

        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getDishId)
                .startsWith(300L);
        assertThat(response.getRecommendations())
                .extracting(item -> item.getDishId())
                .contains(300L);
    }

    @Test
    void vectorDisabledKeepsExistingLocalRecallPath() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(false);
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(mapper.selectAvailableCandidateDishes(any(), eq(80))).thenReturn(List.of(dish(5L)));
        when(mapper.selectPopularCandidateDishes(anyInt())).thenReturn(List.of());
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        service.dishChat(request("\u63a8\u8350 light soup"));

        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getDishId)
                .containsExactly(5L);
        verify(candidateFilterService, never()).selectAllowedDishIds(any(), any(), anyInt());
        verify(vectorRecallService, never()).recallWithDiagnostics(any(), any());
    }

    @Test
    void vectorFailureFallsBackToSqlAllowedCandidateOrder() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        vectorProperties.setFallbackToSqlOnFailure(true);
        LlmUserProfile profile = profile();
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("light soup")
                .build();
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile);
        when(intentParser.parse("\u63a8\u8350 light soup")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(parsedIntent, profile)).thenReturn(parsedIntent);
        when(candidateFilterService.selectAllowedDishIds(any(), eq(parsedIntent), eq(500)))
                .thenReturn(List.of(3L, 7L, 9L));
        when(vectorRecallService.recallWithDiagnostics("light soup", List.of(3L, 7L, 9L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(), true, "qdrant_search_failed"));
        when(mapper.selectCandidateDishesByIds(List.of(3L, 7L, 9L)))
                .thenReturn(List.of(dish(3L), dish(7L), dish(9L)));
        when(mapper.selectPopularCandidateDishes(anyInt())).thenReturn(List.of());
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        LlmRecommendationChatVo response = service.dishChat(request("\u63a8\u8350 light soup"));

        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getDishId)
                .containsExactlyInAnyOrder(3L, 7L, 9L);
        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getVectorScore)
                .containsOnlyNulls();
        assertThat(response.getVectorRecallUsed()).isTrue();
        assertThat(response.getVectorFallbackUsed()).isTrue();
        assertThat(response.getVectorFallbackReason()).isEqualTo("qdrant_search_failed");
    }

    @Test
    void vectorRecallDoesNotUseUnfilteredPopularFillers() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("budget soup")
                .maxPrice(BigDecimal.valueOf(15))
                .build();
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(intentParser.parse("budget soup")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(parsedIntent, profile())).thenReturn(parsedIntent);
        when(candidateFilterService.selectAllowedDishIds(any(), eq(parsedIntent), eq(500)))
                .thenReturn(List.of(11L, 12L));
        when(vectorRecallService.recallWithDiagnostics("budget soup", List.of(11L, 12L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(11L, 0.91)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(11L, 12L)))
                .thenReturn(List.of(dish(11L), dish(12L)));
        when(mapper.selectPopularCandidateDishes(anyInt())).thenReturn(List.of(dish(99L)));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        service.dishChat(request("budget soup"));

        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getDishId)
                .containsExactlyInAnyOrder(11L, 12L);
    }

    @Test
    void exactOnSaleDishMentionBypassesVectorRecall() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("鲜虾藜麦轻食碗")
                .build();
        LlmCandidateDishVo shrimpBowl = dish(19L);
        shrimpBowl.setName("鲜虾藜麦轻食碗");
        shrimpBowl.setStatus("ON_SALE");
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(intentParser.parse("有鲜虾藜麦轻食碗吗")).thenReturn(parsedIntent);
        when(mapper.selectMentionedCandidateDishes(eq("有鲜虾藜麦轻食碗吗"), any(), eq(5)))
                .thenReturn(List.of(shrimpBowl));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        LlmRecommendationChatVo response = service.dishChat(request("有鲜虾藜麦轻食碗吗"));

        assertThat(response.getRecommendations())
                .extracting(LlmRecommendationItemVo::getDishId)
                .containsExactly(19L);
        assertThat(response.getReply()).contains("鲜虾藜麦轻食碗");
        assertThat(reranker.lastRequest).isNull();
        verify(vectorRecallService, never()).recallWithDiagnostics(any(), any());
    }

    @Test
    void exactSoldOutDishMentionReturnsSoldOutMessage() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("金枪鱼玉米沙拉碗")
                .build();
        LlmCandidateDishVo tunaBowl = dish(17L);
        tunaBowl.setName("金枪鱼玉米沙拉碗");
        tunaBowl.setStatus("SOLD_OUT");
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(intentParser.parse("有金枪鱼玉米沙拉碗吗")).thenReturn(parsedIntent);
        when(mapper.selectMentionedCandidateDishes(eq("有金枪鱼玉米沙拉碗吗"), any(), eq(5)))
                .thenReturn(List.of(tunaBowl));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        LlmRecommendationChatVo response = service.dishChat(request("有金枪鱼玉米沙拉碗吗"));

        assertThat(response.getRecommendations()).isEmpty();
        assertThat(response.getReply()).contains("金枪鱼玉米沙拉碗").contains("售罄");
        assertThat(reranker.lastRequest).isNull();
        verify(vectorRecallService, never()).recallWithDiagnostics(any(), any());
    }

    @Test
    void directDishNameMentionCanResolveWithoutModelFoodTerms() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("鲜虾藜麦轻食碗")
                .build();
        LlmCandidateDishVo shrimpBowl = dish(19L);
        shrimpBowl.setName("鲜虾藜麦轻食碗");
        shrimpBowl.setStatus("ON_SALE");
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(intentParser.parse("鲜虾藜麦轻食碗")).thenReturn(parsedIntent);
        when(mapper.selectMentionedCandidateDishes(eq("鲜虾藜麦轻食碗"), any(), eq(5)))
                .thenReturn(List.of(shrimpBowl));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        LlmRecommendationChatVo response = service.dishChat(request("鲜虾藜麦轻食碗"));

        assertThat(response.getRecommendations())
                .extracting(LlmRecommendationItemVo::getDishId)
                .containsExactly(19L);
        verify(vectorRecallService, never()).recallWithDiagnostics(any(), any());
    }

    @Test
    void ingredientOnlyMentionDoesNotBypassVectorRecallWithPartialDishName() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("牛肉")
                .foodTerms(new LinkedHashSet<>(List.of("牛肉")))
                .build();
        LlmCandidateDishVo beefBowl = dish(3L);
        beefBowl.setName("牛肉能量碗");
        beefBowl.setStatus("ON_SALE");
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(intentParser.parse("有牛肉吗")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(any(), any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.selectMentionedCandidateDishes(eq("有牛肉吗"), any(), eq(5)))
                .thenReturn(List.of(beefBowl));
        when(candidateFilterService.selectAllowedDishIds(any(), any(), eq(500))).thenReturn(List.of(3L));
        when(vectorRecallService.recallWithDiagnostics(any(), eq(List.of(3L))))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(3L, 0.88)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(3L))).thenReturn(List.of(beefBowl));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        service.dishChat(request("有牛肉吗"));

        assertThat(reranker.lastRequest).isNotNull();
        verify(vectorRecallService).recallWithDiagnostics(any(), eq(List.of(3L)));
    }

    @Test
    void successfulVectorRecallOnlyFillsSqlCandidatesUpToSampleSize() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        properties.setSampleSize(5);
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("chicken")
                .build();
        List<Long> allowedDishIds = List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L);
        List<Long> expectedLoadedDishIds = List.of(7L, 3L, 1L, 2L, 4L);
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(intentParser.parse("chicken")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(parsedIntent, profile())).thenReturn(parsedIntent);
        when(candidateFilterService.selectAllowedDishIds(any(), eq(parsedIntent), eq(500))).thenReturn(allowedDishIds);
        when(vectorRecallService.recallWithDiagnostics("chicken", allowedDishIds))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(7L, 0.92),
                        new VectorDishRecallService.RecalledDish(3L, 0.88)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(expectedLoadedDishIds))
                .thenReturn(expectedLoadedDishIds.stream().map(this::dish).toList());
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        service.dishChat(request("chicken"));

        verify(mapper).selectCandidateDishesByIds(expectedLoadedDishIds);
        assertThat(reranker.lastRequest.candidates())
                .extracting(LlmCandidateDishVo::getDishId)
                .containsExactlyInAnyOrderElementsOf(expectedLoadedDishIds);
    }

    @Test
    void logsRecommendationObservationMetrics() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("light soup")
                .build();
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(intentParser.parse("light soup")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(parsedIntent, profile())).thenReturn(parsedIntent);
        when(candidateFilterService.selectAllowedDishIds(any(), eq(parsedIntent), eq(500)))
                .thenReturn(List.of(3L, 7L));
        when(vectorRecallService.recallWithDiagnostics("light soup", List.of(3L, 7L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(7L, 0.92)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(7L, 3L)))
                .thenReturn(List.of(dish(3L), dish(7L)));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();
        Logger logger = (Logger) LoggerFactory.getLogger(LlmRecommendationService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            service.dishChat(request("light soup"));
        } finally {
            logger.detachAppender(appender);
        }

        assertThat(appender.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .anySatisfy(message -> {
                    assertThat(message).contains("LLM recommendation observation");
                    assertThat(message).contains("userId=42");
                    assertThat(message).contains("hardFilterCandidateCount=2");
                    assertThat(message).contains("vectorRecalledCount=1");
                    assertThat(message).contains("vectorFallbackUsed=false");
                    assertThat(message).contains("finalRecommendationIds=[7, 3]");
                });
    }

    @Test
    void confirmationInheritsPendingChickenCutletIntentForVectorRecall() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        properties.setMongoEnabled(true);
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        LlmUserProfile profile = profile();
        MongoRecommendationStore store = mock(MongoRecommendationStore.class);
        MongoRecommendationStore.ConversationDocument conversation = new MongoRecommendationStore.ConversationDocument();
        conversation.setId("conv-1");
        conversation.setUserId(42L);
        conversation.setRole(RoleCode.STUDENT.name());
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("\u9e21\u6392");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("\u9e21\u6392")));
        state.setPendingConfirmation(new ConversationIntentState.PendingConfirmation(
                "DISH_OR_QUERY",
                "\u8c6a\u5927\u5927\u9e21\u6392",
                "\u9e21\u6392"
        ));
        conversation.setIntentState(state);
        RecommendationIntent parsedIntent = RecommendationIntent.builder().semanticQueryText("\u5bf9").build();

        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile);
        when(intentParser.parse("\u5bf9")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(any(), eq(profile))).thenAnswer(invocation -> invocation.getArgument(0));
        when(candidateFilterService.selectAllowedDishIds(any(), any(), eq(500))).thenReturn(List.of(10L, 20L));
        when(candidateFilterService.selectProtectedDishIds(any(), any(), any(), eq(80)))
                .thenReturn(List.of(20L));
        when(vectorRecallService.recallWithDiagnostics(any(), any()))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(10L, 0.91)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(20L, 10L))).thenReturn(List.of(dish(10L), dish(20L)));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        when(store.findConversation("conv-1", 42L, RoleCode.STUDENT.name())).thenReturn(Optional.of(conversation));

        LlmRecommendationService service = service(properties, vectorProperties, store);
        authenticateStudent();

        LlmRecommendationChatRequest request = request("\u5bf9");
        request.setConversationId("conv-1");
        service.dishChat(request);

        verify(vectorRecallService).recallWithDiagnostics("\u8c6a\u5927\u5927\u9e21\u6392 \u9e21\u6392", List.of(10L, 20L));
        verify(candidateFilterService).selectProtectedDishIds(any(), any(), eq(List.of("\u9e21\u6392", "\u8c6a\u5927\u5927\u9e21\u6392")), eq(80));
        verify(mapper).selectCandidateDishesByIds(List.of(20L, 10L));
        assertThat(reranker.lastRequest.candidates()).extracting(LlmCandidateDishVo::getDishId).contains(20L);
        verify(store).saveConversation(org.mockito.ArgumentMatchers.argThat(saved ->
                saved.getIntentState() != null && saved.getIntentState().getPendingConfirmation() == null
        ));
    }

    @Test
    void genericRecommendWithoutConversationStateDoesNotUseProtectedRecall() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        LlmUserProfile profile = profile();
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("\u63a8\u8350\u4e00\u4e0b\u5427")
                .build();
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile);
        when(intentParser.parse("\u63a8\u8350\u4e00\u4e0b\u5427")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(any(), eq(profile))).thenAnswer(invocation -> invocation.getArgument(0));
        when(candidateFilterService.selectAllowedDishIds(any(), any(), eq(500))).thenReturn(List.of(1L));
        when(vectorRecallService.recallWithDiagnostics("\u63a8\u8350\u4e00\u4e0b\u5427", List.of(1L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(1L, 0.5)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(1L))).thenReturn(List.of(dish(1L)));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        service.dishChat(request("\u63a8\u8350\u4e00\u4e0b\u5427"));

        verify(candidateFilterService, never()).selectProtectedDishIds(any(), any(), any(), anyInt());
    }

    @Test
    void passesConversationStateProfileAndHistoryToContextualIntentAnalyzer() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        properties.setMongoEnabled(true);
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        LlmUserProfile profile = profile();
        profile.setSummary("Taste preferences: 辣.");
        profile.setLongTermMemory("用户以前偏好辣口");
        ContextCapturingIntentAnalyzer contextualAnalyzer = new ContextCapturingIntentAnalyzer(
                RecommendationIntent.builder()
                        .semanticQueryText("牛肉 清淡 不辣")
                        .foodTerms(new LinkedHashSet<>(List.of("牛肉")))
                        .spiceConstraint(RecommendationIntent.SpiceConstraint.NO_SPICY)
                        .build()
        );
        MongoRecommendationStore store = mock(MongoRecommendationStore.class);
        MongoRecommendationStore.ConversationDocument conversation = new MongoRecommendationStore.ConversationDocument();
        conversation.setId("conv-context");
        conversation.setUserId(42L);
        conversation.setRole(RoleCode.STUDENT.name());
        conversation.setMessages(new ArrayList<>(List.of(
                new MongoRecommendationStore.MessageDocument("user", "那就牛肉清淡一点", java.time.LocalDateTime.now()),
                new MongoRecommendationStore.MessageDocument("assistant", "你想要辣的还是不辣的？", java.time.LocalDateTime.now())
        )));
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("牛肉 清淡");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("牛肉")));
        state.setTasteHints(new LinkedHashSet<>(List.of("清淡")));
        conversation.setIntentState(state);

        when(store.findConversation("conv-context", 42L, RoleCode.STUDENT.name())).thenReturn(Optional.of(conversation));
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile);
        when(preferenceMerger.merge(any(), eq(profile))).thenAnswer(invocation -> invocation.getArgument(0));
        when(candidateFilterService.selectAllowedDishIds(any(), any(), eq(500))).thenReturn(List.of(3L));
        when(candidateFilterService.selectProtectedDishIds(any(), any(), any(), eq(80))).thenReturn(List.of(3L));
        when(vectorRecallService.recallWithDiagnostics("牛肉 清淡 不辣", List.of(3L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(3L, 0.9)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(3L))).thenReturn(List.of(dish(3L)));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties, store, contextualAnalyzer);
        authenticateStudent();

        LlmRecommendationChatRequest request = request("只要不辣一种口味");
        request.setConversationId("conv-context");
        service.dishChat(request);

        assertThat(contextualAnalyzer.lastMessage).isEqualTo("只要不辣一种口味");
        assertThat(contextualAnalyzer.lastContext).isNotNull();
        assertThat(contextualAnalyzer.lastContext.conversationIntentState()).isSameAs(state);
        assertThat(contextualAnalyzer.lastContext.profile()).isSameAs(profile);
        assertThat(contextualAnalyzer.lastContext.conversationHistory())
                .contains("user: 那就牛肉清淡一点", "assistant: 你想要辣的还是不辣的？");
        assertThat(contextualAnalyzer.lastContext.recommendationRequested()).isFalse();
    }

    @Test
    void cleanCommandMarksConversationToIgnorePresetUserProfile() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        properties.setMongoEnabled(true);
        VectorProperties vectorProperties = new VectorProperties();
        MongoRecommendationStore store = mock(MongoRecommendationStore.class);
        when(store.findConversation("conv-clean", 42L, RoleCode.STUDENT.name())).thenReturn(Optional.empty());
        LlmRecommendationService service = service(properties, vectorProperties, store);
        authenticateStudent();

        LlmRecommendationChatRequest request = request("/clean");
        request.setConversationId("conv-clean");
        LlmRecommendationChatVo response = service.dishChat(request);

        assertThat(response.getConversationId()).isEqualTo("conv-clean");
        assertThat(response.getAction()).isEqualTo("CLEAN");
        assertThat(response.getReply()).contains("已切换");
        verify(profileService, never()).getOrRefreshProfile(any(), any());
        assertThat(reranker.lastRequest).isNull();
        verify(store).saveConversation(org.mockito.ArgumentMatchers.argThat(saved ->
                saved.isProfileMemoryDisabled()
                        && saved.getMessages().stream().anyMatch(message -> "/clean".equals(message.getContent()))
        ));
    }

    @Test
    void cleanedConversationContinuesNormalFlowWithBlankUserProfile() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        properties.setMongoEnabled(true);
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(false);
        MongoRecommendationStore store = mock(MongoRecommendationStore.class);
        MongoRecommendationStore.ConversationDocument conversation = new MongoRecommendationStore.ConversationDocument();
        conversation.setId("conv-clean");
        conversation.setUserId(42L);
        conversation.setRole(RoleCode.STUDENT.name());
        conversation.setProfileMemoryDisabled(true);
        conversation.setMessages(new ArrayList<>(List.of(
                new MongoRecommendationStore.MessageDocument("user", "/clean", java.time.LocalDateTime.now())
        )));
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("recommend chicken")
                .build();

        when(store.findConversation("conv-clean", 42L, RoleCode.STUDENT.name())).thenReturn(Optional.of(conversation));
        when(intentParser.parse("recommend chicken")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(any(), any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.selectAvailableCandidateDishes(any(), eq(80))).thenReturn(List.of(dish(5L)));
        when(mapper.selectPopularCandidateDishes(anyInt())).thenReturn(List.of());
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties, store);
        authenticateStudent();

        LlmRecommendationChatRequest request = request("recommend chicken");
        request.setConversationId("conv-clean");
        LlmRecommendationChatVo response = service.dishChat(request);

        verify(profileService, never()).getOrRefreshProfile(any(), any());
        assertThat(reranker.lastRequest.profile().getUserId()).isEqualTo(42L);
        assertThat(reranker.lastRequest.profile().getLongTermMemory()).isNull();
        assertThat(reranker.lastRequest.profile().getShortTermMemory()).isNull();
        assertThat(reranker.lastRequest.profile().getExplicitTasteTags()).isEmpty();
        assertThat(reranker.lastRequest.profile().getAvoidTags()).isEmpty();
        assertThat(response.getRecommendations()).extracting(LlmRecommendationItemVo::getDishId).containsExactly(5L);
        assertThat(response.getMemoryUpdated()).isFalse();
        verify(profileService, never()).saveProfile(any());
        verify(store).saveConversation(org.mockito.ArgumentMatchers.argThat(saved -> saved.isProfileMemoryDisabled()));
    }

    private LlmRecommendationService service(LlmRecommendationProperties properties, VectorProperties vectorProperties) {
        return new LlmRecommendationService(
                properties,
                vectorProperties,
                mapper,
                profileService,
                scoringService,
                diversitySampler,
                reranker,
                intentParser,
                preferenceMerger,
                new ConversationIntentMerger(),
                candidateFilterService,
                vectorRecallService,
                mockMongoProvider()
        );
    }

    private LlmRecommendationService service(
            LlmRecommendationProperties properties,
            VectorProperties vectorProperties,
            MongoRecommendationStore mongoStore,
            RecommendationIntentAnalyzer analyzer
    ) {
        ObjectProvider<MongoRecommendationStore> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mongoStore);
        return new LlmRecommendationService(
                properties,
                vectorProperties,
                mapper,
                profileService,
                scoringService,
                diversitySampler,
                reranker,
                analyzer,
                preferenceMerger,
                new ConversationIntentMerger(),
                candidateFilterService,
                vectorRecallService,
                provider
        );
    }

    @SuppressWarnings("unchecked")
    private LlmRecommendationService service(
            LlmRecommendationProperties properties,
            VectorProperties vectorProperties,
            MongoRecommendationStore mongoStore
    ) {
        ObjectProvider<MongoRecommendationStore> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mongoStore);
        return new LlmRecommendationService(
                properties,
                vectorProperties,
                mapper,
                profileService,
                scoringService,
                diversitySampler,
                reranker,
                intentParser,
                preferenceMerger,
                new ConversationIntentMerger(),
                candidateFilterService,
                vectorRecallService,
                provider
        );
    }

    private LlmRecommendationProperties enabledRecommendationProperties() {
        LlmRecommendationProperties properties = new LlmRecommendationProperties();
        properties.setEnabled(true);
        properties.setRecallSize(80);
        properties.setSampleSize(20);
        return properties;
    }

    private LlmRecommendationChatRequest request(String message) {
        LlmRecommendationChatRequest request = new LlmRecommendationChatRequest();
        request.setMessage(message);
        request.setLimit(2);
        return request;
    }

    private LlmCandidateDishVo dish(Long dishId) {
        LlmCandidateDishVo dish = new LlmCandidateDishVo();
        dish.setDishId(dishId);
        dish.setName("dish-" + dishId);
        dish.setPrice(BigDecimal.valueOf(15));
        dish.setScore(BigDecimal.valueOf(4.5));
        dish.setTasteScore(BigDecimal.valueOf(4.5));
        dish.setPortionScore(BigDecimal.valueOf(4.5));
        dish.setValueScore(BigDecimal.valueOf(4.5));
        dish.setCategoryId(dishId);
        dish.setMerchantId(100L + dishId);
        dish.setTags(new ArrayList<>());
        return dish;
    }

    private LlmUserProfile profile() {
        return LlmUserProfile.builder()
                .userId(42L)
                .role(RoleCode.STUDENT.name())
                .build();
    }

    private void authenticateStudent() {
        AuthenticatedUser user = new AuthenticatedUser(42L, "student", List.of(RoleCode.STUDENT.name()));
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(user, null));
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<MongoRecommendationStore> mockMongoProvider() {
        return mock(ObjectProvider.class);
    }

    private static class CapturingReranker implements RecommendationReranker {

        private RerankRequest lastRequest;

        @Override
        public RerankResult rerank(RerankRequest request) {
            this.lastRequest = request;
            List<LlmCandidateDishVo> ranked = request.candidates().stream()
                    .limit(request.limit())
                    .toList();
            return new RerankResult(
                    LocalRecommendationReranker.ACTION_RECOMMEND,
                    "ok",
                    ranked,
                    Map.of(),
                    null,
                    null,
                    null,
                    false,
                    null,
                    List.of()
            );
        }
    }

    private static class ContextCapturingIntentAnalyzer implements ContextualRecommendationIntentAnalyzer {

        private final RecommendationIntent intent;
        private String lastMessage;
        private Context lastContext;

        private ContextCapturingIntentAnalyzer(RecommendationIntent intent) {
            this.intent = intent;
        }

        @Override
        public RecommendationIntent parse(String message) {
            this.lastMessage = message;
            return intent;
        }

        @Override
        public RecommendationIntent parse(String message, Context context) {
            this.lastMessage = message;
            this.lastContext = context;
            return intent;
        }
    }
}
