package com.eatnow.backend.llmrecommendation.service;

import com.eatnow.backend.common.enums.RoleCode;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.common.utils.SecurityUtils;
import com.eatnow.backend.config.VectorProperties;
import com.eatnow.backend.llmrecommendation.config.LlmRecommendationProperties;
import com.eatnow.backend.llmrecommendation.dto.LlmRecommendationChatRequest;
import com.eatnow.backend.llmrecommendation.dto.LlmRecommendationConstraints;
import com.eatnow.backend.llmrecommendation.intent.ConversationIntentMerger;
import com.eatnow.backend.llmrecommendation.intent.ConversationIntentState;
import com.eatnow.backend.llmrecommendation.intent.ContextualRecommendationIntentAnalyzer;
import com.eatnow.backend.llmrecommendation.intent.EffectiveRecommendationIntent;
import com.eatnow.backend.llmrecommendation.intent.RecommendationIntent;
import com.eatnow.backend.llmrecommendation.intent.RecommendationIntentAnalyzer;
import com.eatnow.backend.llmrecommendation.intent.UserPreferenceMerger;
import com.eatnow.backend.llmrecommendation.mapper.LlmRecommendationMapper;
import com.eatnow.backend.llmrecommendation.mongo.MongoRecommendationStore;
import com.eatnow.backend.llmrecommendation.rerank.LocalRecommendationReranker;
import com.eatnow.backend.llmrecommendation.rerank.RecommendationReranker;
import com.eatnow.backend.llmrecommendation.vo.LlmCandidateDishVo;
import com.eatnow.backend.llmrecommendation.vo.LlmDishImageRelationVo;
import com.eatnow.backend.llmrecommendation.vo.LlmDishTagRelationVo;
import com.eatnow.backend.llmrecommendation.vo.LlmRecommendationChatVo;
import com.eatnow.backend.llmrecommendation.vo.LlmRecommendationItemVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LlmRecommendationService {

    private static final String ACTION_CLEAN = "CLEAN";
    private static final String CLEAN_COMMAND = "/clean";

    private final LlmRecommendationProperties properties;
    private final VectorProperties vectorProperties;
    private final LlmRecommendationMapper recommendationMapper;
    private final LlmRecommendationProfileService profileService;
    private final LlmRecommendationScoringService scoringService;
    private final LlmRecommendationDiversitySampler diversitySampler;
    private final RecommendationReranker reranker;
    private final RecommendationIntentAnalyzer intentParser;
    private final UserPreferenceMerger preferenceMerger;
    private final ConversationIntentMerger conversationIntentMerger;
    private final DishCandidateFilterService candidateFilterService;
    private final VectorDishRecallService vectorRecallService;
    private final ObjectProvider<MongoRecommendationStore> mongoStoreProvider;

    public LlmRecommendationChatVo dishChat(LlmRecommendationChatRequest request) {
        return chat(request, resolveDishRecommendationRole());
    }

    private String resolveDishRecommendationRole() {
        if (SecurityUtils.hasRole(RoleCode.STUDENT)) {
            return RoleCode.STUDENT.name();
        }
        if (SecurityUtils.hasRole(RoleCode.MERCHANT)) {
            return RoleCode.MERCHANT.name();
        }
        SecurityUtils.requireRole(RoleCode.STUDENT);
        return RoleCode.STUDENT.name();
    }

    private LlmRecommendationChatVo chat(LlmRecommendationChatRequest request, String role) {
        if (!properties.isEnabled()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "LLM recommendation module is disabled");
        }
        validateConstraints(request.getConstraints());
        Long userId = SecurityUtils.getCurrentUserId();
        int limit = normalizeLimit(request.getLimit());
        String conversationId = normalizeConversationId(request.getConversationId());
        if (isCleanMemoryCommand(request.getMessage())) {
            return cleanProfileMemoryForConversation(conversationId, userId, role);
        }
        boolean recommendationRequested = isRecommendationRequested(request.getMessage());

        boolean profileMemoryDisabled = isProfileMemoryDisabled(conversationId, userId, role);
        LlmUserProfile profile = profileMemoryDisabled
                ? blankProfile(userId, role)
                : profileService.getOrRefreshProfile(userId, role);
        List<String> history = loadConversationHistory(conversationId, userId, role);
        ConversationIntentState conversationState = loadConversationIntentState(conversationId, userId, role);
        RecommendationIntent parsedIntent = parseCurrentIntent(
                request,
                conversationState,
                profile,
                history,
                recommendationRequested
        );
        EffectiveRecommendationIntent effectiveIntent = conversationIntentMerger.merge(
                request.getMessage(),
                parsedIntent,
                conversationState,
                recommendationRequested
        );
        RecommendationIntent mergedIntent = preferenceMerger.merge(effectiveIntent.intent(), profile);
        if (mergedIntent == null) {
            mergedIntent = effectiveIntent.intent();
        }
        EffectiveRecommendationIntent finalEffectiveIntent = new EffectiveRecommendationIntent(
                mergedIntent,
                effectiveIntent.updatedState(),
                effectiveIntent.recommendationRequested(),
                effectiveIntent.explicitFoodTerms(),
                effectiveIntent.confirmedPending()
        );
        String effectiveMessage = StringUtils.hasText(finalEffectiveIntent.intent().getSemanticQueryText())
                ? finalEffectiveIntent.intent().getSemanticQueryText()
                : request.getMessage();
        List<String> explicitFoodTerms = new ArrayList<>(finalEffectiveIntent.explicitFoodTerms());
        Optional<LlmRecommendationChatVo> exactMentionResponse = resolveExactMentionResponse(
                conversationId,
                request.getMessage(),
                explicitFoodTerms
        );
        if (exactMentionResponse.isPresent()) {
            return exactMentionResponse.get();
        }

        CandidateRecallResult recallResult = recallCandidates(request, mergedIntent, explicitFoodTerms);
        List<LlmCandidateDishVo> recalled = recallResult.candidates();
        if (recalled.isEmpty() && !recallResult.vectorRecallUsed()) {
            recalled = recommendationMapper.selectPopularCandidateDishes(properties.getRecallSize());
            decorate(recalled);
        }
        if (recalled.isEmpty() && finalEffectiveIntent.recommendationRequested()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "No on-sale dishes are available for LLM recommendation");
        }

        scoringService.score(recalled, profile, effectiveMessage, request.getConstraints());
        List<LlmCandidateDishVo> popularFillers = recallResult.vectorRecallUsed()
                ? List.of()
                : recommendationMapper.selectPopularCandidateDishes(properties.getRecallSize());
        decorate(popularFillers);
        scoringService.score(popularFillers, profile, effectiveMessage, request.getConstraints());

        int sampleSize = Math.max(limit, properties.getSampleSize());
        List<LlmCandidateDishVo> sampled = diversitySampler.sample(recalled, popularFillers, sampleSize);
        RecommendationReranker.RerankResult rerankResult = reranker.rerank(
                new RecommendationReranker.RerankRequest(
                        effectiveMessage,
                        profile,
                        history,
                        sampled,
                        limit,
                        finalEffectiveIntent.recommendationRequested(),
                        explicitMatchDishIds(sampled, finalEffectiveIntent.explicitFoodTerms())
                )
        );

        List<String> llmFoodTerms = rerankResult.foodTerms();
        if (llmFoodTerms != null && !llmFoodTerms.isEmpty()) {
            llmFoodTerms.stream()
                    .filter(term -> term != null && term.length() <= 10)
                    .limit(5)
                    .forEach(term -> finalEffectiveIntent.updatedState().getExplicitFoodTerms().add(term));
        }

        List<LlmRecommendationItemVo> recommendations = toRecommendationItems(
                rerankResult.rankedCandidates(),
                rerankResult.reasons()
        );
        logRecommendationObservation(
                conversationId,
                userId,
                role,
                finalEffectiveIntent.recommendationRequested(),
                recallResult,
                sampled,
                recommendations,
                rerankResult
        );
        boolean memoryUpdated = profileMemoryDisabled ? false : updateProfileMemory(profile, rerankResult);
        saveConversation(
                conversationId,
                userId,
                role,
                request.getMessage(),
                rerankResult.reply(),
                rerankResult,
                recommendations,
                finalEffectiveIntent.updatedState(),
                profileMemoryDisabled
        );
        return LlmRecommendationChatVo.builder()
                .conversationId(conversationId)
                .action(rerankResult.action())
                .reply(rerankResult.reply())
                .recommendations(recommendations)
                .fallbackUsed(rerankResult.fallbackUsed())
                .fallbackReason(rerankResult.fallbackReason())
                .vectorRecallUsed(recallResult.vectorRecallUsed())
                .vectorFallbackUsed(recallResult.vectorFallbackUsed())
                .vectorFallbackReason(recallResult.vectorFallbackReason())
                .conversationSummary(rerankResult.conversationSummary())
                .longTermMemory(profile.getLongTermMemory())
                .shortTermMemory(profile.getShortTermMemory())
                .memoryUpdated(memoryUpdated)
                .profileUpdatedAt(profile.getUpdatedAt())
                .build();
    }

    private Optional<LlmRecommendationChatVo> resolveExactMentionResponse(
            String conversationId,
            String message,
            List<String> explicitFoodTerms
    ) {
        if (!isExactMentionQuery(message, explicitFoodTerms)) {
            return Optional.empty();
        }
        List<String> terms = explicitFoodTerms == null
                ? List.of()
                : explicitFoodTerms.stream()
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        List<LlmCandidateDishVo> mentioned = recommendationMapper.selectMentionedCandidateDishes(message, terms, 5);
        if (mentioned == null || mentioned.isEmpty()) {
            return Optional.empty();
        }
        mentioned = mentioned.stream()
                .filter(candidate -> isExactDishNameMention(message, terms, candidate.getName()))
                .toList();
        if (mentioned.isEmpty()) {
            return Optional.empty();
        }
        decorate(mentioned);
        Optional<LlmCandidateDishVo> onSale = mentioned.stream()
                .filter(candidate -> "ON_SALE".equals(candidate.getStatus()))
                .findFirst();
        if (onSale.isPresent()) {
            LlmCandidateDishVo candidate = onSale.get();
            candidate.setSoftScore(Math.max(candidate.getSoftScore(), 100.0));
            return Optional.of(LlmRecommendationChatVo.builder()
                    .conversationId(conversationId)
                    .action(LocalRecommendationReranker.ACTION_RECOMMEND)
                    .reply("有的，" + candidate.getName() + " 当前在售。")
                    .recommendations(toRecommendationItems(List.of(candidate), Map.of(
                            candidate.getDishId(), "你点名的菜品当前在售。"
                    )))
                    .fallbackUsed(false)
                    .vectorRecallUsed(false)
                    .vectorFallbackUsed(false)
                    .memoryUpdated(false)
                    .build());
        }
        Optional<LlmCandidateDishVo> soldOut = mentioned.stream()
                .filter(candidate -> "SOLD_OUT".equals(candidate.getStatus()))
                .findFirst();
        return soldOut.map(candidate -> LlmRecommendationChatVo.builder()
                .conversationId(conversationId)
                .action(LocalRecommendationReranker.ACTION_ASK)
                .reply(candidate.getName() + " 当前已售罄。")
                .recommendations(List.of())
                .fallbackUsed(false)
                .vectorRecallUsed(false)
                .vectorFallbackUsed(false)
                .memoryUpdated(false)
                .build());
    }

    private boolean isExactMentionQuery(String message, List<String> explicitFoodTerms) {
        if (!StringUtils.hasText(message)) {
            return false;
        }
        String normalized = message.trim();
        if (normalized.contains("不想吃")
                || normalized.contains("不要")
                || normalized.contains("不吃")
                || normalized.contains("换")) {
            return false;
        }
        if (normalized.contains("有没有")
                || normalized.startsWith("有")
                || normalized.startsWith("还有")
                || normalized.endsWith("吗")
                || normalized.endsWith("嘛")
                || normalized.endsWith("么")
                || normalized.endsWith("呢")
                || normalized.endsWith("?")
                || normalized.endsWith("？")) {
            return true;
        }
        if (normalized.length() <= 20 && !normalized.contains("推荐")) {
            return true;
        }
        if (explicitFoodTerms == null || explicitFoodTerms.isEmpty()) {
            return false;
        }
        return explicitFoodTerms.stream()
                .filter(StringUtils::hasText)
                .anyMatch(term -> normalized.equals(term.trim()));
    }

    private boolean isExactDishNameMention(String message, List<String> terms, String dishName) {
        if (!StringUtils.hasText(dishName)) {
            return false;
        }
        String normalizedDishName = dishName.trim();
        if (StringUtils.hasText(message) && message.trim().contains(normalizedDishName)) {
            return true;
        }
        if (terms == null || terms.isEmpty()) {
            return false;
        }
        return terms.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .anyMatch(term -> term.equals(normalizedDishName));
    }

    private boolean isCleanMemoryCommand(String message) {
        return StringUtils.hasText(message) && CLEAN_COMMAND.equals(message.trim());
    }

    private LlmRecommendationChatVo cleanProfileMemoryForConversation(String conversationId, Long userId, String role) {
        String reply = "已切换为无预设记忆模式，本次对话后续将不再读取你的长期记忆和偏好画像。";
        Optional<MongoRecommendationStore> store = getMongoStore();
        if (store.isPresent()) {
            try {
                MongoRecommendationStore.ConversationDocument conversation = store.get()
                        .findConversation(conversationId, userId, role)
                        .orElseGet(() -> newConversation(conversationId, userId, role));
                conversation.setProfileMemoryDisabled(true);
                conversation.getMessages().add(new MongoRecommendationStore.MessageDocument("user", CLEAN_COMMAND, LocalDateTime.now()));
                conversation.getMessages().add(new MongoRecommendationStore.MessageDocument("assistant", reply, LocalDateTime.now()));
                if (conversation.getMessages().size() > 30) {
                    conversation.setMessages(new ArrayList<>(conversation.getMessages()
                            .subList(conversation.getMessages().size() - 30, conversation.getMessages().size())));
                }
                conversation.setLastAction(ACTION_CLEAN);
                conversation.setUpdatedAt(LocalDateTime.now());
                store.get().saveConversation(conversation);
            } catch (RuntimeException exception) {
                log.warn("Mongo conversation clean marker save failed, clean response returned without persistence", exception);
            }
        }
        return LlmRecommendationChatVo.builder()
                .conversationId(conversationId)
                .action(ACTION_CLEAN)
                .reply(reply)
                .recommendations(List.of())
                .fallbackUsed(false)
                .vectorRecallUsed(false)
                .vectorFallbackUsed(false)
                .memoryUpdated(false)
                .build();
    }

    private LlmUserProfile blankProfile(Long userId, String role) {
        return LlmUserProfile.builder()
                .userId(userId)
                .role(role)
                .explicitTasteTags(Set.of())
                .avoidTags(Set.of())
                .tagWeights(Map.of())
                .categoryWeights(Map.of())
                .canteenWeights(Map.of())
                .favoriteDishNames(List.of())
                .eatenDishNames(List.of())
                .highRatedDishNames(List.of())
                .summary("Profile memory is disabled for this conversation; use only the current request and public dish signals.")
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private CandidateRecallResult recallCandidates(
            LlmRecommendationChatRequest request,
            RecommendationIntent mergedIntent,
            List<String> explicitFoodTerms
    ) {
        if (!vectorProperties.isEnabled()) {
            List<LlmCandidateDishVo> candidates = selectSqlCandidates(request);
            return new CandidateRecallResult(candidates, false, false, null, candidates.size(), 0);
        }

        List<Long> allowedDishIds = candidateFilterService.selectAllowedDishIds(
                request.getConstraints(),
                mergedIntent,
                vectorAllowedCandidateLimit()
        );
        if (allowedDishIds.isEmpty()) {
            return new CandidateRecallResult(List.of(), true, false, null, 0, 0);
        }

        String semanticQueryText = StringUtils.hasText(mergedIntent.getSemanticQueryText())
                ? mergedIntent.getSemanticQueryText()
                : request.getMessage();
        List<Long> protectedDishIds = explicitFoodTerms == null || explicitFoodTerms.isEmpty()
                ? List.of()
                : candidateFilterService.selectProtectedDishIds(
                request.getConstraints(),
                mergedIntent,
                explicitFoodTerms,
                properties.getRecallSize()
        );
        VectorDishRecallService.RecallResult vectorRecallResult = vectorRecallService.recallWithDiagnostics(
                semanticQueryText,
                allowedDishIds
        );
        boolean vectorFallbackUsed = vectorRecallResult.fallbackUsed();
        String vectorFallbackReason = vectorRecallResult.fallbackReason();
        List<VectorDishRecallService.RecalledDish> vectorRecalled = vectorRecallResult.dishes();
        if (vectorFallbackUsed) {
            log.warn("Vector recall unavailable, using SQL candidate order, reason={}", vectorFallbackReason);
        } else {
            log.info("Vector recall completed, semanticQueryLength={}, recalledCount={}, allowedCount={}",
                    semanticQueryText == null ? null : semanticQueryText.length(),
                    vectorRecalled.size(),
                    allowedDishIds.size());
        }
        List<Long> vectorDishIds = vectorRecalled.stream()
                .map(VectorDishRecallService.RecalledDish::dishId)
                .filter(id -> id != null && allowedDishIds.contains(id))
                .distinct()
                .toList();
        Map<Long, Double> vectorScores = vectorRecalled.stream()
                .filter(result -> result.dishId() != null)
                .collect(Collectors.toMap(
                        VectorDishRecallService.RecalledDish::dishId,
                        VectorDishRecallService.RecalledDish::score,
                        (first, ignored) -> first,
                        LinkedHashMap::new
                ));

        int recallFillLimit = vectorFallbackUsed
                ? properties.getRecallSize()
                : Math.max(normalizeLimit(request.getLimit()), properties.getSampleSize());
        List<Long> selectedDishIds = fillWithProtectedAndSqlCandidates(
                protectedDishIds,
                vectorDishIds,
                allowedDishIds,
                recallFillLimit
        );
        List<LlmCandidateDishVo> candidates = loadCandidatesPreservingOrder(selectedDishIds);
        for (LlmCandidateDishVo candidate : candidates) {
            candidate.setVectorScore(vectorScores.get(candidate.getDishId()));
            if (candidate.getVectorScore() != null && StringUtils.hasText(semanticQueryText)) {
                candidate.setSemanticMatchText(semanticQueryText);
            }
        }
        decorate(candidates);
        return new CandidateRecallResult(
                candidates,
                true,
                vectorFallbackUsed,
                vectorFallbackReason,
                allowedDishIds.size(),
                vectorRecalled.size()
        );
    }

    private List<LlmCandidateDishVo> selectSqlCandidates(LlmRecommendationChatRequest request) {
        List<LlmCandidateDishVo> candidates = recommendationMapper.selectAvailableCandidateDishes(
                    request.getConstraints(),
                    properties.getRecallSize()
            );
        decorate(candidates);
        return candidates;
    }

    private int vectorAllowedCandidateLimit() {
        return Math.max(properties.getRecallSize(), vectorProperties.getFilteredCandidateLimit());
    }

    private List<Long> fillWithProtectedAndSqlCandidates(
            List<Long> protectedDishIds,
            List<Long> vectorDishIds,
            List<Long> allowedDishIds,
            int limit
    ) {
        int safeLimit = Math.max(1, Math.min(limit, properties.getRecallSize()));
        List<Long> selected = new ArrayList<>();
        Set<Long> selectedSet = new java.util.LinkedHashSet<>();
        for (Long dishId : protectedDishIds == null ? List.<Long>of() : protectedDishIds) {
            if (selected.size() >= safeLimit) {
                break;
            }
            if (dishId != null && allowedDishIds.contains(dishId) && selectedSet.add(dishId)) {
                selected.add(dishId);
            }
        }
        for (Long dishId : vectorDishIds == null ? List.<Long>of() : vectorDishIds) {
            if (selected.size() >= safeLimit) {
                break;
            }
            if (dishId != null && allowedDishIds.contains(dishId) && selectedSet.add(dishId)) {
                selected.add(dishId);
            }
        }
        for (Long allowedDishId : allowedDishIds) {
            if (selected.size() >= safeLimit) {
                break;
            }
            if (allowedDishId != null && selectedSet.add(allowedDishId)) {
                selected.add(allowedDishId);
            }
        }
        return selected;
    }

    private RecommendationIntent parseCurrentIntent(
            LlmRecommendationChatRequest request,
            ConversationIntentState conversationState,
            LlmUserProfile profile,
            List<String> history,
            boolean recommendationRequested
    ) {
        try {
            if (intentParser instanceof ContextualRecommendationIntentAnalyzer contextualAnalyzer) {
                return contextualAnalyzer.parse(
                        request.getMessage(),
                        new ContextualRecommendationIntentAnalyzer.Context(
                                conversationState,
                                profile,
                                history,
                                recommendationRequested
                        )
                );
            }
            return intentParser.parse(request.getMessage());
        } catch (RuntimeException exception) {
            log.warn("Recommendation intent parsing failed, using raw message as semantic query", exception);
            return RecommendationIntent.builder()
                    .semanticQueryText(request.getMessage())
                    .build();
        }
    }

    private List<LlmCandidateDishVo> loadCandidatesPreservingOrder(List<Long> dishIds) {
        if (dishIds == null || dishIds.isEmpty()) {
            return List.of();
        }
        Map<Long, LlmCandidateDishVo> byId = recommendationMapper.selectCandidateDishesByIds(dishIds).stream()
                .collect(Collectors.toMap(
                        LlmCandidateDishVo::getDishId,
                        candidate -> candidate,
                        (first, ignored) -> first,
                        LinkedHashMap::new
                ));
        List<LlmCandidateDishVo> ordered = new ArrayList<>();
        for (Long dishId : dishIds) {
            LlmCandidateDishVo candidate = byId.get(dishId);
            if (candidate != null) {
                ordered.add(candidate);
            }
        }
        return ordered;
    }

    private void logRecommendationObservation(
            String conversationId,
            Long userId,
            String role,
            boolean recommendationRequested,
            CandidateRecallResult recallResult,
            List<LlmCandidateDishVo> sampled,
            List<LlmRecommendationItemVo> recommendations,
            RecommendationReranker.RerankResult rerankResult
    ) {
        log.info(
                "LLM recommendation observation conversationId={} userId={} role={} recommendationRequested={} hardFilterCandidateCount={} recalledCandidateCount={} vectorRecallUsed={} vectorRecalledCount={} vectorFallbackUsed={} vectorFallbackReason={} sampledCandidateCount={} finalRecommendationIds={} fallbackUsed={} fallbackReason={}",
                conversationId,
                userId,
                role,
                recommendationRequested,
                recallResult.hardFilterCandidateCount(),
                recallResult.candidates().size(),
                recallResult.vectorRecallUsed(),
                recallResult.vectorRecalledCount(),
                recallResult.vectorFallbackUsed(),
                recallResult.vectorFallbackReason(),
                sampled == null ? 0 : sampled.size(),
                recommendationIds(recommendations),
                rerankResult.fallbackUsed(),
                rerankResult.fallbackReason()
        );
    }

    private List<Long> recommendationIds(List<LlmRecommendationItemVo> recommendations) {
        if (recommendations == null || recommendations.isEmpty()) {
            return List.of();
        }
        return recommendations.stream()
                .map(LlmRecommendationItemVo::getDishId)
                .toList();
    }

    private Set<Long> explicitMatchDishIds(List<LlmCandidateDishVo> candidates, Set<String> explicitFoodTerms) {
        if (candidates == null || candidates.isEmpty() || explicitFoodTerms == null || explicitFoodTerms.isEmpty()) {
            return Set.of();
        }
        return candidates.stream()
                .filter(candidate -> matchesAnyExplicitTerm(candidate, explicitFoodTerms))
                .map(LlmCandidateDishVo::getDishId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    private boolean matchesAnyExplicitTerm(LlmCandidateDishVo candidate, Set<String> explicitFoodTerms) {
        return explicitFoodTerms.stream().anyMatch(term ->
                containsTerm(candidate.getName(), term)
                        || containsTerm(candidate.getDescription(), term)
                        || containsTerm(candidate.getCategoryName(), term)
                        || containsTerm(candidate.getMerchantName(), term)
                        || containsTerm(candidate.getStallName(), term)
                        || containsTerm(candidate.getCanteenName(), term)
                        || (candidate.getTags() != null && candidate.getTags().stream().anyMatch(tag -> containsTerm(tag, term)))
        );
    }

    private boolean containsTerm(String value, String term) {
        return StringUtils.hasText(value) && StringUtils.hasText(term) && value.contains(term);
    }

    private void decorate(List<LlmCandidateDishVo> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return;
        }
        List<Long> dishIds = candidates.stream().map(LlmCandidateDishVo::getDishId).toList();
        Map<Long, List<String>> imageMap = buildImageMap(dishIds);
        Map<Long, List<String>> tagMap = buildTagMap(dishIds);
        for (LlmCandidateDishVo candidate : candidates) {
            List<String> images = new ArrayList<>(imageMap.getOrDefault(candidate.getDishId(), Collections.emptyList()));
            if (images.isEmpty() && StringUtils.hasText(candidate.getCoverImageUrl())) {
                images.add(candidate.getCoverImageUrl());
            }
            candidate.setImages(images);
            candidate.setTags(tagMap.getOrDefault(candidate.getDishId(), Collections.emptyList()));
        }
    }

    private Map<Long, List<String>> buildImageMap(List<Long> dishIds) {
        Map<Long, List<String>> imageMap = new LinkedHashMap<>();
        for (LlmDishImageRelationVo relation : recommendationMapper.selectDishImages(dishIds)) {
            if (StringUtils.hasText(relation.getImageUrl())) {
                imageMap.computeIfAbsent(relation.getDishId(), key -> new ArrayList<>()).add(relation.getImageUrl());
            }
        }
        return imageMap;
    }

    private Map<Long, List<String>> buildTagMap(List<Long> dishIds) {
        Map<Long, List<String>> tagMap = new LinkedHashMap<>();
        for (LlmDishTagRelationVo relation : recommendationMapper.selectDishTags(dishIds)) {
            if (StringUtils.hasText(relation.getTagName())) {
                tagMap.computeIfAbsent(relation.getDishId(), key -> new ArrayList<>()).add(relation.getTagName());
            }
        }
        return tagMap;
    }

    private List<LlmRecommendationItemVo> toRecommendationItems(
            List<LlmCandidateDishVo> candidates,
            Map<Long, String> reasons
    ) {
        List<LlmRecommendationItemVo> items = new ArrayList<>();
        if (candidates == null || candidates.isEmpty()) {
            return items;
        }
        Map<Long, String> safeReasons = reasons == null ? Collections.emptyMap() : reasons;
        for (LlmCandidateDishVo candidate : candidates) {
            items.add(LlmRecommendationItemVo.builder()
                    .dishId(candidate.getDishId())
                    .name(candidate.getName())
                    .description(candidate.getDescription())
                    .price(candidate.getPrice())
                    .score(candidate.getScore())
                    .categoryId(candidate.getCategoryId())
                    .categoryName(candidate.getCategoryName())
                    .canteenId(candidate.getCanteenId())
                    .canteenName(candidate.getCanteenName())
                    .stallId(candidate.getStallId())
                    .stallName(candidate.getStallName())
                    .merchantId(candidate.getMerchantId())
                    .merchantName(candidate.getMerchantName())
                    .images(candidate.getImages())
                    .tags(candidate.getTags())
                    .softScore(BigDecimal.valueOf(candidate.getSoftScore()).setScale(2, RoundingMode.HALF_UP))
                    .recommendReason(safeReasons.getOrDefault(candidate.getDishId(), candidate.getCurrentRecommendReason()))
                    .build());
        }
        return items;
    }

    private List<String> loadConversationHistory(String conversationId, Long userId, String role) {
        Optional<MongoRecommendationStore> store = getMongoStore();
        if (store.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return store.get()
                    .findConversation(conversationId, userId, role)
                    .map(conversation -> conversation.getMessages().stream()
                            .skip(Math.max(0, conversation.getMessages().size() - 30))
                            .map(message -> message.getRole() + ": " + message.getContent())
                            .toList())
                    .orElse(Collections.emptyList());
        } catch (RuntimeException exception) {
            log.warn("Mongo conversation read failed, recommendation continues without history", exception);
            return Collections.emptyList();
        }
    }

    private void saveConversation(
            String conversationId,
            Long userId,
            String role,
            String userMessage,
            String assistantReply,
            RecommendationReranker.RerankResult rerankResult,
            List<LlmRecommendationItemVo> recommendations,
            ConversationIntentState intentState,
            boolean profileMemoryDisabled
    ) {
        Optional<MongoRecommendationStore> store = getMongoStore();
        if (store.isEmpty()) {
            return;
        }
        try {
            MongoRecommendationStore.ConversationDocument conversation = store.get()
                    .findConversation(conversationId, userId, role)
                    .orElseGet(() -> newConversation(conversationId, userId, role));
            conversation.getMessages().add(new MongoRecommendationStore.MessageDocument("user", userMessage, LocalDateTime.now()));
            conversation.getMessages().add(new MongoRecommendationStore.MessageDocument("assistant", assistantReply, LocalDateTime.now()));
            if (conversation.getMessages().size() > 30) {
                conversation.setMessages(new ArrayList<>(conversation.getMessages()
                        .subList(conversation.getMessages().size() - 30, conversation.getMessages().size())));
            }
            conversation.setLastRecommendations(recommendations);
            conversation.setLastAction(rerankResult.action());
            conversation.setConversationSummary(rerankResult.conversationSummary());
            conversation.setIntentState(intentState);
            conversation.setProfileMemoryDisabled(conversation.isProfileMemoryDisabled() || profileMemoryDisabled);
            conversation.setUpdatedAt(LocalDateTime.now());
            store.get().saveConversation(conversation);
        } catch (RuntimeException exception) {
            log.warn("Mongo conversation save failed, recommendation response has already been built", exception);
        }
    }

    private MongoRecommendationStore.ConversationDocument newConversation(String conversationId, Long userId, String role) {
        MongoRecommendationStore.ConversationDocument document = new MongoRecommendationStore.ConversationDocument();
        document.setId(conversationId);
        document.setUserId(userId);
        document.setRole(role);
        document.setCreatedAt(LocalDateTime.now());
        document.setMessages(new ArrayList<>());
        return document;
    }

    private ConversationIntentState loadConversationIntentState(String conversationId, Long userId, String role) {
        Optional<MongoRecommendationStore> store = getMongoStore();
        if (store.isEmpty()) {
            return null;
        }
        try {
            return store.get()
                    .findConversation(conversationId, userId, role)
                    .map(MongoRecommendationStore.ConversationDocument::getIntentState)
                    .orElse(null);
        } catch (RuntimeException exception) {
            log.warn("Mongo conversation intent state read failed, recommendation continues without state", exception);
            return null;
        }
    }

    private Optional<MongoRecommendationStore> getMongoStore() {
        if (!properties.isMongoEnabled()) {
            return Optional.empty();
        }
        return Optional.ofNullable(mongoStoreProvider.getIfAvailable());
    }

    private boolean isProfileMemoryDisabled(String conversationId, Long userId, String role) {
        Optional<MongoRecommendationStore> store = getMongoStore();
        if (store.isEmpty()) {
            return false;
        }
        try {
            return store.get()
                    .findConversation(conversationId, userId, role)
                    .map(MongoRecommendationStore.ConversationDocument::isProfileMemoryDisabled)
                    .orElse(false);
        } catch (RuntimeException exception) {
            log.warn("Mongo conversation clean marker read failed, recommendation continues with profile memory", exception);
            return false;
        }
    }

    private boolean updateProfileMemory(LlmUserProfile profile, RecommendationReranker.RerankResult rerankResult) {
        if (!LocalRecommendationReranker.ACTION_RECOMMEND.equals(rerankResult.action())) {
            return false;
        }
        boolean changed = false;
        if (StringUtils.hasText(rerankResult.longTermMemory())
                && !rerankResult.longTermMemory().equals(profile.getLongTermMemory())) {
            profile.setLongTermMemory(rerankResult.longTermMemory());
            changed = true;
        }
        if (StringUtils.hasText(rerankResult.shortTermMemory())
                && !rerankResult.shortTermMemory().equals(profile.getShortTermMemory())) {
            profile.setShortTermMemory(rerankResult.shortTermMemory());
            changed = true;
        }
        if (changed) {
            profileService.saveProfile(profile);
        }
        return changed;
    }

    private boolean isRecommendationRequested(String message) {
        if (!StringUtils.hasText(message)) {
            return false;
        }
        String normalized = message.trim().toLowerCase();
        return normalized.contains("\u63a8\u8350")
                || normalized.contains("\u5e2e\u6211\u9009")
                || normalized.contains("\u4f60\u51b3\u5b9a")
                || normalized.contains("\u5f00\u59cb\u9009")
                || normalized.contains("\u5c31\u6309")
                || normalized.contains("\u5c31\u8fd9\u4e9b")
                || normalized.contains("\u53ef\u4ee5\u4e86")
                || normalized.contains("\u5403\u4ec0\u4e48")
                || normalized.contains("\u968f\u4fbf")
                || normalized.contains("\u6765\u4e00\u4e2a")
                || normalized.contains("\u9009\u4e00\u4e2a");
    }

    private void validateConstraints(LlmRecommendationConstraints constraints) {
        if (constraints == null) {
            return;
        }
        if (constraints.getMinPrice() != null
                && constraints.getMaxPrice() != null
                && constraints.getMinPrice().compareTo(constraints.getMaxPrice()) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "minPrice cannot be greater than maxPrice");
        }
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return 3;
        }
        return Math.min(limit, 3);
    }

    private String normalizeConversationId(String conversationId) {
        if (!StringUtils.hasText(conversationId)) {
            return UUID.randomUUID().toString();
        }
        return conversationId.trim();
    }

    private record CandidateRecallResult(
            List<LlmCandidateDishVo> candidates,
            boolean vectorRecallUsed,
            boolean vectorFallbackUsed,
            String vectorFallbackReason,
            int hardFilterCandidateCount,
            int vectorRecalledCount
    ) {
    }
}
