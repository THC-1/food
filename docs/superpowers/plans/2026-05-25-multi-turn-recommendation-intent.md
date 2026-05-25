# Multi-Turn Recommendation Intent Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Preserve the user's short-term dish intent across follow-up messages like confirmation replies and generic "recommend now" commands.

**Architecture:** Add a focused conversation-intent layer before candidate recall. The service will load a Mongo-backed `ConversationIntentState`, parse the current message, merge both into an `EffectiveRecommendationIntent`, use that effective intent for filtering/vector recall, protect explicit lexical matches in the candidate pool, and save the updated state after the response.

**Tech Stack:** Java 17, Spring Boot 3.5, MyBatis XML mappers, MongoTemplate-backed conversation documents, JUnit 5, AssertJ, Mockito.

---

## File Structure

Create:

- `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentState.java`
  - POJO for short-term conversation state stored in Mongo.
- `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentMerger.java`
  - Deterministic classifier and merger for current message + stored state + parsed intent.
- `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/EffectiveRecommendationIntent.java`
  - Return object containing effective `RecommendationIntent`, updated state, recommendation trigger, and explicit terms.
- `backend/src/test/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentMergerTest.java`
  - Unit tests for confirmation, inheritance, generic trigger behavior, and clearing.

Modify:

- `backend/src/main/java/com/eatnow/backend/llmrecommendation/mongo/MongoRecommendationStore.java`
  - Add `ConversationIntentState intentState` to `ConversationDocument`.
- `backend/src/main/java/com/eatnow/backend/llmrecommendation/mapper/LlmRecommendationMapper.java`
  - Add mapper method for protected lexical candidate ids.
- `backend/src/main/resources/mapper/LlmRecommendationMapper.xml`
  - Add SQL that reuses public availability filters and hard constraints while matching explicit terms.
- `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/DishCandidateFilterService.java`
  - Add reusable filter creation and protected lexical recall method.
- `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/DishCandidateFilterServiceTest.java`
  - Verify protected term recall uses the same hard filter plus explicit terms.
- `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationService.java`
  - Load/save intent state, call merger, use effective message/intent for recall and scoring, and put protected ids first.
- `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationServiceVectorRecallTest.java`
  - Verify inherited chicken-cutlet intent affects vector query and candidate ordering.
- `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/RecommendationReranker.java`
  - Extend `RerankRequest` with explicit matched ids.
- `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationReranker.java`
  - Preserve explicit matched candidates before distinct-category filling.
- `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java`
  - Preserve explicit matched candidates in parser fallback and include `explicitMatch` in candidate payload.
- `backend/src/test/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationRerankerTest.java`
  - Verify category diversity does not drop explicit matches.
- `backend/src/test/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationRerankerTest.java`
  - Verify prompt marks explicit matches.

## Implementation Tasks

### Task 1: Add Conversation Intent State And Merger

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentState.java`
- Create: `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/EffectiveRecommendationIntent.java`
- Create: `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentMerger.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentMergerTest.java`

- [ ] **Step 1: Write the failing merger tests**

Create `backend/src/test/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentMergerTest.java`:

```java
package com.eatnow.backend.llmrecommendation.intent;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConversationIntentMergerTest {

    private final ConversationIntentMerger merger = new ConversationIntentMerger();

    @Test
    void confirmationUsesPendingDishAndRequestsRecommendation() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("\u9e21\u6392");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("\u9e21\u6392")));
        state.setPendingConfirmation(new ConversationIntentState.PendingConfirmation(
                "DISH_OR_QUERY",
                "\u8c6a\u5927\u5927\u9e21\u6392",
                "\u9e21\u6392"
        ));

        EffectiveRecommendationIntent result = merger.merge(
                "\u5bf9",
                RecommendationIntent.builder().semanticQueryText("\u5bf9").build(),
                state,
                false
        );

        assertThat(result.recommendationRequested()).isTrue();
        assertThat(result.intent().getSemanticQueryText()).contains("\u8c6a\u5927\u5927\u9e21\u6392", "\u9e21\u6392");
        assertThat(result.explicitFoodTerms()).containsExactly("\u9e21\u6392", "\u8c6a\u5927\u5927\u9e21\u6392");
        assertThat(result.updatedState().getPendingConfirmation()).isNull();
    }

    @Test
    void genericRecommendInheritsPreviousFoodTermWhenStateExists() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("\u8fa3\u7684 \u9e21\u8089 \u9e21\u6392");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("\u9e21\u8089", "\u9e21\u6392")));

        EffectiveRecommendationIntent result = merger.merge(
                "\u63a8\u8350\u4e00\u4e0b\u5427",
                RecommendationIntent.builder().semanticQueryText("\u63a8\u8350\u4e00\u4e0b\u5427").build(),
                state,
                true
        );

        assertThat(result.recommendationRequested()).isTrue();
        assertThat(result.intent().getSemanticQueryText()).isEqualTo("\u8fa3\u7684 \u9e21\u8089 \u9e21\u6392");
        assertThat(result.explicitFoodTerms()).containsExactly("\u9e21\u8089", "\u9e21\u6392");
    }

    @Test
    void genericRecommendWithoutStateStaysGeneric() {
        EffectiveRecommendationIntent result = merger.merge(
                "\u63a8\u8350\u4e00\u4e0b\u5427",
                RecommendationIntent.builder().semanticQueryText("\u63a8\u8350\u4e00\u4e0b\u5427").build(),
                null,
                true
        );

        assertThat(result.recommendationRequested()).isTrue();
        assertThat(result.intent().getSemanticQueryText()).isEqualTo("\u63a8\u8350\u4e00\u4e0b\u5427");
        assertThat(result.explicitFoodTerms()).isEmpty();
    }

    @Test
    void questionExtractsChickenCutletFoodTerm() {
        EffectiveRecommendationIntent result = merger.merge(
                "\u6709\u9e21\u6392\u5417\uff1f",
                RecommendationIntent.builder().semanticQueryText("\u6709\u9e21\u6392\u5417\uff1f").build(),
                null,
                false
        );

        assertThat(result.recommendationRequested()).isFalse();
        assertThat(result.explicitFoodTerms()).containsExactly("\u9e21\u6392");
        assertThat(result.updatedState().getSemanticQueryText()).contains("\u9e21\u6392");
    }

    @Test
    void clearingOldFoodTermRemovesItFromState() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("\u8fa3\u7684 \u9e21\u8089 \u9e21\u6392");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("\u9e21\u8089", "\u9e21\u6392")));

        EffectiveRecommendationIntent result = merger.merge(
                "\u4e0d\u8981\u9e21\u6392\u4e86\uff0c\u6362\u6e05\u6de1\u70b9",
                RecommendationIntent.builder()
                        .semanticQueryText("\u4e0d\u8981\u9e21\u6392\u4e86\uff0c\u6362\u6e05\u6de1\u70b9")
                        .tasteHints(new LinkedHashSet<>(List.of("\u6e05\u6de1")))
                        .build(),
                state,
                false
        );

        assertThat(result.explicitFoodTerms()).containsExactly("\u9e21\u8089");
        assertThat(result.intent().getSemanticQueryText()).doesNotContain("\u9e21\u6392");
        assertThat(result.intent().getTasteHints()).contains("\u6e05\u6de1");
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run:

```powershell
cd backend
mvn -Dtest=ConversationIntentMergerTest test
```

Expected: compilation fails because `ConversationIntentState`, `EffectiveRecommendationIntent`, and `ConversationIntentMerger` do not exist.

- [ ] **Step 3: Add `ConversationIntentState`**

Create `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentState.java`:

```java
package com.eatnow.backend.llmrecommendation.intent;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Data
@NoArgsConstructor
public class ConversationIntentState {

    private String semanticQueryText;
    private Set<String> explicitFoodTerms = new LinkedHashSet<>();
    private Set<String> tasteHints = new LinkedHashSet<>();
    private PendingConfirmation pendingConfirmation;
    private LocalDateTime updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PendingConfirmation {
        private String type;
        private String text;
        private String sourceQuery;
    }
}
```

- [ ] **Step 4: Add `EffectiveRecommendationIntent`**

Create `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/EffectiveRecommendationIntent.java`:

```java
package com.eatnow.backend.llmrecommendation.intent;

import java.util.LinkedHashSet;
import java.util.Set;

public record EffectiveRecommendationIntent(
        RecommendationIntent intent,
        ConversationIntentState updatedState,
        boolean recommendationRequested,
        Set<String> explicitFoodTerms,
        boolean confirmedPending
) {
    public EffectiveRecommendationIntent {
        explicitFoodTerms = explicitFoodTerms == null ? new LinkedHashSet<>() : new LinkedHashSet<>(explicitFoodTerms);
    }
}
```

- [ ] **Step 5: Add `ConversationIntentMerger`**

Create `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentMerger.java`:

```java
package com.eatnow.backend.llmrecommendation.intent;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class ConversationIntentMerger {

    private static final List<String> CONTINUATION_TERMS = List.of(
            "\u5bf9", "\u662f", "\u6ca1\u9519", "\u5c31\u662f", "\u53ef\u4ee5", "\u597d", "\u55ef", "\u5c31\u8fd9\u4e2a",
            "\u63a8\u8350", "\u63a8\u8350\u4e00\u4e0b", "\u63a8\u8350\u4e00\u4e0b\u5427", "\u6765\u4e00\u4e2a", "\u9009\u4e00\u4e2a"
    );
    private static final Pattern HAS_TERM = Pattern.compile(".*(?:\u6709|有没有)([^，。！？?\\s]+)(?:吗|嘛|么)?[？?]?$");
    private static final Pattern WANT_TERM = Pattern.compile(".*(?:想吃|要吃|来点|来份)([^，。！？?\\s]+).*");
    private static final Pattern CLEAR_TERM = Pattern.compile(".*(?:不要|不想吃)([^，。！？?\\s]+)了.*");

    public EffectiveRecommendationIntent merge(
            String message,
            RecommendationIntent parsedIntent,
            ConversationIntentState currentState,
            boolean currentRecommendationRequested
    ) {
        RecommendationIntent safeParsed = parsedIntent == null ? new RecommendationIntent() : parsedIntent;
        ConversationIntentState state = copyState(currentState);
        String normalizedMessage = normalize(message);
        LinkedHashSet<String> terms = new LinkedHashSet<>(safeSet(state.getExplicitFoodTerms()));
        LinkedHashSet<String> currentTerms = extractFoodTerms(normalizedMessage);
        removeClearedTerms(normalizedMessage, terms);
        terms.addAll(currentTerms);

        boolean hasState = hasConversationState(state);
        boolean continuation = isContinuation(normalizedMessage);
        boolean confirmedPending = false;
        boolean recommendationRequested = currentRecommendationRequested;

        if (continuation && hasState) {
            recommendationRequested = true;
            ConversationIntentState.PendingConfirmation pending = state.getPendingConfirmation();
            if (pending != null) {
                addIfText(terms, pending.getSourceQuery());
                addIfText(terms, pending.getText());
                state.setPendingConfirmation(null);
                confirmedPending = true;
            }
        }

        RecommendationIntent effective = safeParsed.toBuilder()
                .dietaryExclusions(new LinkedHashSet<>(safeSet(safeParsed.getDietaryExclusions())))
                .tasteHints(mergedTasteHints(safeParsed, state))
                .semanticQueryText(resolveSemanticQuery(safeParsed, state, terms, continuation && hasState))
                .build();

        state.setExplicitFoodTerms(terms);
        state.setTasteHints(new LinkedHashSet<>(effective.getTasteHints()));
        state.setSemanticQueryText(effective.getSemanticQueryText());
        state.setUpdatedAt(LocalDateTime.now());

        return new EffectiveRecommendationIntent(effective, state, recommendationRequested, terms, confirmedPending);
    }

    private ConversationIntentState copyState(ConversationIntentState original) {
        ConversationIntentState copy = new ConversationIntentState();
        if (original == null) {
            return copy;
        }
        copy.setSemanticQueryText(original.getSemanticQueryText());
        copy.setExplicitFoodTerms(new LinkedHashSet<>(safeSet(original.getExplicitFoodTerms())));
        copy.setTasteHints(new LinkedHashSet<>(safeSet(original.getTasteHints())));
        copy.setPendingConfirmation(original.getPendingConfirmation());
        copy.setUpdatedAt(original.getUpdatedAt());
        return copy;
    }

    private boolean hasConversationState(ConversationIntentState state) {
        return state.getPendingConfirmation() != null
                || !safeSet(state.getExplicitFoodTerms()).isEmpty()
                || StringUtils.hasText(state.getSemanticQueryText());
    }

    private boolean isContinuation(String message) {
        return CONTINUATION_TERMS.stream().anyMatch(term -> message.equals(term) || message.contains(term));
    }

    private LinkedHashSet<String> extractFoodTerms(String message) {
        LinkedHashSet<String> terms = new LinkedHashSet<>();
        addMatch(terms, HAS_TERM.matcher(message));
        addMatch(terms, WANT_TERM.matcher(message));
        return terms;
    }

    private void addMatch(Set<String> terms, Matcher matcher) {
        if (matcher.matches()) {
            addIfText(terms, cleanTerm(matcher.group(1)));
        }
    }

    private void removeClearedTerms(String message, Set<String> terms) {
        Matcher matcher = CLEAR_TERM.matcher(message);
        if (!matcher.matches()) {
            return;
        }
        String cleared = cleanTerm(matcher.group(1));
        terms.removeIf(term -> term.equals(cleared) || term.contains(cleared) || cleared.contains(term));
    }

    private String resolveSemanticQuery(
            RecommendationIntent parsed,
            ConversationIntentState state,
            Set<String> terms,
            boolean inheritState
    ) {
        if (inheritState && StringUtils.hasText(state.getSemanticQueryText())) {
            return state.getSemanticQueryText();
        }
        String parsedText = parsed.getSemanticQueryText();
        if (StringUtils.hasText(parsedText) && !isContinuation(normalize(parsedText))) {
            return appendMissingTerms(parsedText.trim(), terms);
        }
        if (StringUtils.hasText(state.getSemanticQueryText())) {
            return appendMissingTerms(state.getSemanticQueryText(), terms);
        }
        return terms.stream().collect(Collectors.joining(" "));
    }

    private LinkedHashSet<String> mergedTasteHints(RecommendationIntent parsed, ConversationIntentState state) {
        LinkedHashSet<String> hints = new LinkedHashSet<>(safeSet(state.getTasteHints()));
        hints.addAll(safeSet(parsed.getTasteHints()));
        return hints;
    }

    private String appendMissingTerms(String text, Set<String> terms) {
        StringBuilder builder = new StringBuilder(text == null ? "" : text.trim());
        for (String term : terms) {
            if (StringUtils.hasText(term) && !builder.toString().contains(term)) {
        if (builder.length() > 0) {
                    builder.append(' ');
                }
                builder.append(term);
            }
        }
        return builder.toString().trim();
    }

    private void addIfText(Set<String> terms, String value) {
        String cleaned = cleanTerm(value);
        if (StringUtils.hasText(cleaned)) {
            terms.add(cleaned);
        }
    }

    private String cleanTerm(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("^(吗|嘛|么|的)", "")
                .replaceAll("(吗|嘛|么|吧|呢|呀|啊|的)$", "")
                .trim();
    }

    private Set<String> safeSet(Set<String> source) {
        return source == null ? Set.of() : source;
    }

    private String normalize(String message) {
        return message == null ? "" : message.trim();
    }
}
```

- [ ] **Step 6: Run merger tests**

Run:

```powershell
cd backend
mvn -Dtest=ConversationIntentMergerTest test
```

Expected: all tests pass.

- [ ] **Step 7: Commit**

```powershell
git add backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentState.java `
        backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/EffectiveRecommendationIntent.java `
        backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentMerger.java `
        backend/src/test/java/com/eatnow/backend/llmrecommendation/intent/ConversationIntentMergerTest.java
git commit -m "feat: add conversation intent merger"
```

### Task 2: Persist Intent State And Add Protected Lexical Recall

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/mongo/MongoRecommendationStore.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/mapper/LlmRecommendationMapper.java`
- Modify: `backend/src/main/resources/mapper/LlmRecommendationMapper.xml`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/DishCandidateFilterService.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/DishCandidateFilterServiceTest.java`

- [ ] **Step 1: Write the failing protected recall test**

Append to `DishCandidateFilterServiceTest`:

```java
    @Test
    void selectsProtectedDishIdsUsingSameHardFilterAndExplicitTerms() {
        LlmRecommendationConstraints constraints = new LlmRecommendationConstraints();
        constraints.setCanteenId(8L);
        RecommendationIntent intent = RecommendationIntent.builder()
                .maxPrice(BigDecimal.valueOf(25))
                .dietaryExclusions(new LinkedHashSet<>(List.of("\u725b\u8089")))
                .build();
        when(mapper.selectProtectedCandidateDishIds(org.mockito.ArgumentMatchers.any(), eq(List.of("\u9e21\u6392")), eq(10)))
                .thenReturn(List.of(101L));

        List<Long> dishIds = service.selectProtectedDishIds(constraints, intent, List.of("\u9e21\u6392"), 10);

        assertThat(dishIds).containsExactly(101L);
        ArgumentCaptor<DishCandidateFilter> captor = ArgumentCaptor.forClass(DishCandidateFilter.class);
        verify(mapper).selectProtectedCandidateDishIds(captor.capture(), eq(List.of("\u9e21\u6392")), eq(10));
        assertThat(captor.getValue().getCanteenId()).isEqualTo(8L);
        assertThat(captor.getValue().getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(25));
        assertThat(captor.getValue().getDietaryExclusions()).containsExactly("\u725b\u8089");
    }
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd backend
mvn -Dtest=DishCandidateFilterServiceTest test
```

Expected: compilation fails because `selectProtectedDishIds` and `selectProtectedCandidateDishIds` do not exist.

- [ ] **Step 3: Add state field to Mongo conversation**

In `MongoRecommendationStore.ConversationDocument`, add:

```java
        private com.eatnow.backend.llmrecommendation.intent.ConversationIntentState intentState;
```

Add getters and setters:

```java
        public com.eatnow.backend.llmrecommendation.intent.ConversationIntentState getIntentState() {
            return intentState;
        }

        public void setIntentState(com.eatnow.backend.llmrecommendation.intent.ConversationIntentState intentState) {
            this.intentState = intentState;
        }
```

- [ ] **Step 4: Add mapper method**

In `LlmRecommendationMapper.java`, add:

```java
    List<Long> selectProtectedCandidateDishIds(
            @Param("filter") DishCandidateFilter filter,
            @Param("terms") List<String> terms,
            @Param("limit") int limit
    );
```

- [ ] **Step 5: Add service method and reuse filter creation**

In `DishCandidateFilterService.java`, add:

```java
    public List<Long> selectProtectedDishIds(
            LlmRecommendationConstraints constraints,
            RecommendationIntent intent,
            List<String> explicitFoodTerms,
            int limit
    ) {
        if (explicitFoodTerms == null || explicitFoodTerms.isEmpty()) {
            return List.of();
        }
        List<String> terms = explicitFoodTerms.stream()
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (terms.isEmpty()) {
            return List.of();
        }
        return recommendationMapper.selectProtectedCandidateDishIds(toFilter(constraints, intent), terms, Math.max(1, limit));
    }
```

Keep `toFilter` private and unchanged except for allowing this new method to call it.

- [ ] **Step 6: Add MyBatis protected lexical SQL**

Add this select after `selectCandidateDishIds` in `LlmRecommendationMapper.xml`:

```xml
    <select id="selectProtectedCandidateDishIds" resultType="java.lang.Long">
        SELECT d.id
        <include refid="PublicDishJoins"/>
        <include refid="PublicOnSaleDishWhere"/>
        <if test="filter != null and filter.canteenId != null">
            AND d.canteen_id = #{filter.canteenId}
        </if>
        <if test="filter != null and filter.stallId != null">
            AND d.stall_id = #{filter.stallId}
        </if>
        <if test="filter != null and filter.merchantId != null">
            AND d.merchant_id = #{filter.merchantId}
        </if>
        <if test="filter != null and filter.categoryId != null">
            AND d.category_id = #{filter.categoryId}
        </if>
        <if test="filter != null and filter.minPrice != null">
            AND d.price <![CDATA[>=]]> #{filter.minPrice}
        </if>
        <if test="filter != null and filter.maxPrice != null">
            AND d.price <![CDATA[<=]]> #{filter.maxPrice}
        </if>
        <if test="filter != null and filter.tagIds != null and filter.tagIds.size() > 0">
            AND EXISTS (
                SELECT 1
                FROM dish_tag dt
                WHERE dt.dish_id = d.id
                  AND dt.tag_id IN
                  <foreach collection="filter.tagIds" item="tagId" open="(" separator="," close=")">
                      #{tagId}
                  </foreach>
            )
        </if>
        <if test="filter != null and filter.dietaryExclusions != null and filter.dietaryExclusions.size() > 0">
            <foreach collection="filter.dietaryExclusions" item="term">
                AND d.name NOT LIKE CONCAT('%', #{term}, '%')
                AND (d.description IS NULL OR d.description NOT LIKE CONCAT('%', #{term}, '%'))
            </foreach>
            AND NOT EXISTS (
                SELECT 1
                FROM dish_tag dt_ex
                INNER JOIN tag t_ex ON t_ex.id = dt_ex.tag_id
                WHERE dt_ex.dish_id = d.id
                  AND t_ex.status = 'ACTIVE'
                  AND (
                  <foreach collection="filter.dietaryExclusions" item="term" separator=" OR ">
                      t_ex.name LIKE CONCAT('%', #{term}, '%')
                  </foreach>
                  )
            )
        </if>
        <choose>
            <when test="terms != null and terms.size() > 0">
                AND (
                <foreach collection="terms" item="term" separator=" OR ">
                    d.name LIKE CONCAT('%', #{term}, '%')
                    OR (d.description IS NOT NULL AND d.description LIKE CONCAT('%', #{term}, '%'))
                    OR (cg.name IS NOT NULL AND cg.name LIKE CONCAT('%', #{term}, '%'))
                    OR m.name LIKE CONCAT('%', #{term}, '%')
                    OR s.name LIKE CONCAT('%', #{term}, '%')
                    OR c.name LIKE CONCAT('%', #{term}, '%')
                    OR EXISTS (
                        SELECT 1
                        FROM dish_tag dt_match
                        INNER JOIN tag t_match ON t_match.id = dt_match.tag_id
                        WHERE dt_match.dish_id = d.id
                          AND t_match.status = 'ACTIVE'
                          AND t_match.name LIKE CONCAT('%', #{term}, '%')
                    )
                </foreach>
                )
            </when>
            <otherwise>
                AND 1 = 0
            </otherwise>
        </choose>
        ORDER BY d.average_score DESC, (d.favorite_count * 3 + d.review_count * 2 + d.view_count) DESC, d.id DESC
        LIMIT #{limit}
    </select>
```

- [ ] **Step 7: Run protected recall tests**

Run:

```powershell
cd backend
mvn -Dtest=DishCandidateFilterServiceTest test
```

Expected: all tests pass.

- [ ] **Step 8: Commit**

```powershell
git add backend/src/main/java/com/eatnow/backend/llmrecommendation/mongo/MongoRecommendationStore.java `
        backend/src/main/java/com/eatnow/backend/llmrecommendation/mapper/LlmRecommendationMapper.java `
        backend/src/main/resources/mapper/LlmRecommendationMapper.xml `
        backend/src/main/java/com/eatnow/backend/llmrecommendation/service/DishCandidateFilterService.java `
        backend/src/test/java/com/eatnow/backend/llmrecommendation/service/DishCandidateFilterServiceTest.java
git commit -m "feat: add protected dish term recall"
```

### Task 3: Use Effective Intent In Recommendation Service

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationService.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationServiceVectorRecallTest.java`

- [ ] **Step 1: Write failing service tests**

Append to `LlmRecommendationServiceVectorRecallTest`:

```java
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
        com.eatnow.backend.llmrecommendation.intent.ConversationIntentState state =
                new com.eatnow.backend.llmrecommendation.intent.ConversationIntentState();
        state.setSemanticQueryText("\u9e21\u6392");
        state.setExplicitFoodTerms(new java.util.LinkedHashSet<>(List.of("\u9e21\u6392")));
        state.setPendingConfirmation(new com.eatnow.backend.llmrecommendation.intent.ConversationIntentState.PendingConfirmation(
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
        when(candidateFilterService.selectProtectedDishIds(any(), any(), eq(List.of("\u9e21\u6392", "\u8c6a\u5927\u5927\u9e21\u6392")), eq(80)))
                .thenReturn(List.of(20L));
        when(vectorRecallService.recallWithDiagnostics("\u8c6a\u5927\u5927\u9e21\u6392 \u9e21\u6392", List.of(10L, 20L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(
                        new VectorDishRecallService.RecalledDish(10L, 0.91)
                ), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(20L, 10L))).thenReturn(List.of(dish(10L), dish(20L)));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        when(store.findConversation("conv-1", 42L, RoleCode.STUDENT.name())).thenReturn(java.util.Optional.of(conversation));

        LlmRecommendationService service = service(properties, vectorProperties, store);
        authenticateStudent();

        LlmRecommendationChatRequest request = request("\u5bf9");
        request.setConversationId("conv-1");
        service.dishChat(request);

        assertThat(reranker.lastRequest.candidates()).extracting(LlmCandidateDishVo::getDishId).startsWith(20L);
        verify(store).saveConversation(org.mockito.ArgumentMatchers.argThat(saved ->
                saved.getIntentState() != null && saved.getIntentState().getPendingConfirmation() == null
        ));
    }

    @Test
    void genericRecommendWithoutConversationStateDoesNotProtectedRecall() {
        LlmRecommendationProperties properties = enabledRecommendationProperties();
        VectorProperties vectorProperties = new VectorProperties();
        vectorProperties.setEnabled(true);
        RecommendationIntent parsedIntent = RecommendationIntent.builder()
                .semanticQueryText("\u63a8\u8350\u4e00\u4e0b\u5427")
                .build();
        when(profileService.getOrRefreshProfile(42L, RoleCode.STUDENT.name())).thenReturn(profile());
        when(intentParser.parse("\u63a8\u8350\u4e00\u4e0b\u5427")).thenReturn(parsedIntent);
        when(preferenceMerger.merge(any(), eq(profile()))).thenAnswer(invocation -> invocation.getArgument(0));
        when(candidateFilterService.selectAllowedDishIds(any(), any(), eq(500))).thenReturn(List.of(1L));
        when(vectorRecallService.recallWithDiagnostics("\u63a8\u8350\u4e00\u4e0b\u5427", List.of(1L)))
                .thenReturn(new VectorDishRecallService.RecallResult(List.of(new VectorDishRecallService.RecalledDish(1L, 0.5)), false, null));
        when(mapper.selectCandidateDishesByIds(List.of(1L))).thenReturn(List.of(dish(1L)));
        when(mapper.selectDishImages(any())).thenReturn(List.of());
        when(mapper.selectDishTags(any())).thenReturn(List.of());
        LlmRecommendationService service = service(properties, vectorProperties);
        authenticateStudent();

        service.dishChat(request("\u63a8\u8350\u4e00\u4e0b\u5427"));

        verify(candidateFilterService, never()).selectProtectedDishIds(any(), any(), any(), anyInt());
    }
```

Add overloads in the test helper section:

```java
    private LlmRecommendationService service(
            LlmRecommendationProperties properties,
            VectorProperties vectorProperties,
            MongoRecommendationStore mongoStore
    ) {
        @SuppressWarnings("unchecked")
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
                new com.eatnow.backend.llmrecommendation.intent.ConversationIntentMerger(),
                candidateFilterService,
                vectorRecallService,
                provider
        );
    }
```

Update the existing `service(properties, vectorProperties)` helper constructor call to include `new ConversationIntentMerger()` before `candidateFilterService`.

- [ ] **Step 2: Run service tests to verify they fail**

Run:

```powershell
cd backend
mvn -Dtest=LlmRecommendationServiceVectorRecallTest test
```

Expected: compilation fails because `LlmRecommendationService` does not accept `ConversationIntentMerger`, and service behavior does not use protected recall.

- [ ] **Step 3: Inject and use merger in service**

In `LlmRecommendationService`, add imports:

```java
import com.eatnow.backend.llmrecommendation.intent.ConversationIntentMerger;
import com.eatnow.backend.llmrecommendation.intent.ConversationIntentState;
import com.eatnow.backend.llmrecommendation.intent.EffectiveRecommendationIntent;
```

Add constructor field:

```java
    private final ConversationIntentMerger conversationIntentMerger;
```

In `chat`, after loading `history`, load state and merge:

```java
        ConversationIntentState conversationState = loadConversationIntentState(conversationId, userId, role);
        RecommendationIntent parsedIntent = parseCurrentIntent(request);
        EffectiveRecommendationIntent effectiveIntent = conversationIntentMerger.merge(
                request.getMessage(),
                parsedIntent,
                conversationState,
                recommendationRequested
        );
        RecommendationIntent mergedIntent = preferenceMerger.merge(effectiveIntent.intent(), profile);
        EffectiveRecommendationIntent finalEffectiveIntent = new EffectiveRecommendationIntent(
                mergedIntent,
                effectiveIntent.updatedState(),
                effectiveIntent.recommendationRequested(),
                effectiveIntent.explicitFoodTerms(),
                effectiveIntent.confirmedPending()
        );
```

Pass `finalEffectiveIntent` into recall/scoring/rerank/save instead of reparsing later.

- [ ] **Step 4: Replace `recallCandidates` signature**

Change:

```java
    private CandidateRecallResult recallCandidates(LlmRecommendationChatRequest request, LlmUserProfile profile)
```

to:

```java
    private CandidateRecallResult recallCandidates(
            LlmRecommendationChatRequest request,
            RecommendationIntent mergedIntent,
            List<String> explicitFoodTerms
    )
```

Inside the vector path, remove `intentParser.parse` and `preferenceMerger.merge`. Use the provided `mergedIntent`.

Add protected ids before vector ids:

```java
        List<Long> protectedDishIds = candidateFilterService.selectProtectedDishIds(
                request.getConstraints(),
                mergedIntent,
                explicitFoodTerms,
                properties.getRecallSize()
        );
```

Only call this method when `explicitFoodTerms` is not empty.

After vector recall:

```java
        List<Long> selectedDishIds = fillWithProtectedAndSqlCandidates(protectedDishIds, vectorDishIds, allowedDishIds);
```

Add helper:

```java
    private List<Long> fillWithProtectedAndSqlCandidates(
            List<Long> protectedDishIds,
            List<Long> vectorDishIds,
            List<Long> allowedDishIds
    ) {
        List<Long> selected = new ArrayList<>();
        Set<Long> selectedSet = new java.util.LinkedHashSet<>();
        for (Long dishId : protectedDishIds == null ? List.<Long>of() : protectedDishIds) {
            if (dishId != null && allowedDishIds.contains(dishId) && selectedSet.add(dishId)) {
                selected.add(dishId);
            }
        }
        for (Long dishId : vectorDishIds == null ? List.<Long>of() : vectorDishIds) {
            if (selected.size() >= properties.getRecallSize()) {
                break;
            }
            if (dishId != null && allowedDishIds.contains(dishId) && selectedSet.add(dishId)) {
                selected.add(dishId);
            }
        }
        for (Long allowedDishId : allowedDishIds) {
            if (selected.size() >= properties.getRecallSize()) {
                break;
            }
            if (allowedDishId != null && selectedSet.add(allowedDishId)) {
                selected.add(allowedDishId);
            }
        }
        return selected;
    }
```

- [ ] **Step 5: Add state loading and saving helpers**

Add:

```java
    private RecommendationIntent parseCurrentIntent(LlmRecommendationChatRequest request) {
        try {
            return intentParser.parse(request.getMessage());
        } catch (RuntimeException exception) {
            log.warn("Recommendation intent parsing failed, using raw message as semantic query", exception);
            return RecommendationIntent.builder()
                    .semanticQueryText(request.getMessage())
                    .build();
        }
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
```

Modify `saveConversation` signature to accept `ConversationIntentState intentState`, then set:

```java
            conversation.setIntentState(intentState);
```

- [ ] **Step 6: Use effective message for scoring and rerank**

Before scoring, compute:

```java
        String effectiveMessage = StringUtils.hasText(finalEffectiveIntent.intent().getSemanticQueryText())
                ? finalEffectiveIntent.intent().getSemanticQueryText()
                : request.getMessage();
```

Use `effectiveMessage` in both `scoringService.score` calls and in `RerankRequest`.

- [ ] **Step 7: Update service constructor tests**

All direct `new LlmRecommendationService(...)` calls in tests must include:

```java
new ConversationIntentMerger()
```

between `preferenceMerger` and `candidateFilterService`.

- [ ] **Step 8: Run service tests**

Run:

```powershell
cd backend
mvn -Dtest=LlmRecommendationServiceVectorRecallTest,LlmRecommendationServiceSecurityTest test
```

Expected: all tests pass.

- [ ] **Step 9: Commit**

```powershell
git add backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationService.java `
        backend/src/test/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationServiceVectorRecallTest.java `
        backend/src/test/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationServiceSecurityTest.java
git commit -m "feat: apply conversation intent to dish recall"
```

### Task 4: Preserve Explicit Matches In Rerank Diversity

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/RecommendationReranker.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationReranker.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationRerankerTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationRerankerTest.java`

- [ ] **Step 1: Write failing local reranker test**

Append to `LocalRecommendationRerankerTest`:

```java
    @Test
    void keepsExplicitMatchBeforeCategoryDiversityRemovesSameCategory() {
        LlmCandidateDishVo explicit = dish(1L, "\u8c6a\u5927\u5927\u9e21\u6392", 70);
        explicit.setCategoryId(5L);
        LlmCandidateDishVo sameCategoryHigher = dish(2L, "\u9999\u8fa3\u9e21\u817f\u996d", 95);
        sameCategoryHigher.setCategoryId(5L);

        RecommendationReranker.RerankResult result = reranker.rerank(new RecommendationReranker.RerankRequest(
                "\u9e21\u6392",
                LlmUserProfile.builder().userId(1L).role("STUDENT").build(),
                Collections.emptyList(),
                List.of(sameCategoryHigher, explicit),
                1,
                true,
                java.util.Set.of(1L)
        ));

        assertThat(result.rankedCandidates()).extracting(LlmCandidateDishVo::getDishId).containsExactly(1L);
    }
```

- [ ] **Step 2: Write failing OpenAI prompt test**

Append to `OpenAiCompatibleRecommendationRerankerTest`:

```java
    @Test
    void promptMarksExplicitMatchCandidates() throws Exception {
        LlmCandidateDishVo explicit = candidate(1L);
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
```

If this test class does not already have a `candidate(Long id)` helper, add:

```java
    private LlmCandidateDishVo candidate(Long id) {
        LlmCandidateDishVo candidate = new LlmCandidateDishVo();
        candidate.setDishId(id);
        candidate.setName("dish-" + id);
        return candidate;
    }
```

- [ ] **Step 3: Run reranker tests to verify they fail**

Run:

```powershell
cd backend
mvn -Dtest=LocalRecommendationRerankerTest,OpenAiCompatibleRecommendationRerankerTest test
```

Expected: compilation fails because `RerankRequest` does not accept explicit matched ids.

- [ ] **Step 4: Extend `RerankRequest`**

In `RecommendationReranker.java`, change the request record to include:

```java
        Set<Long> explicitMatchDishIds
```

Add compact constructor:

```java
        public RerankRequest {
            explicitMatchDishIds = explicitMatchDishIds == null ? Set.of() : Set.copyOf(explicitMatchDishIds);
        }
```

Update imports with `java.util.Set`.

- [ ] **Step 5: Update all request construction sites**

Existing tests and service code that create `RerankRequest` must pass `Set.of()` when there are no explicit matches.

In `LlmRecommendationService`, pass:

```java
explicitMatchDishIds(sampled, finalEffectiveIntent.explicitFoodTerms())
```

Add helper:

```java
    private Set<Long> explicitMatchDishIds(List<LlmCandidateDishVo> candidates, Set<String> explicitFoodTerms) {
        if (candidates == null || candidates.isEmpty() || explicitFoodTerms == null || explicitFoodTerms.isEmpty()) {
            return Set.of();
        }
        return candidates.stream()
                .filter(candidate -> matchesAnyExplicitTerm(candidate, explicitFoodTerms))
                .map(LlmCandidateDishVo::getDishId)
                .filter(java.util.Objects::nonNull)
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
                        || candidate.getTags().stream().anyMatch(tag -> containsTerm(tag, term))
        );
    }

    private boolean containsTerm(String value, String term) {
        return StringUtils.hasText(value) && StringUtils.hasText(term) && value.contains(term);
    }
```

- [ ] **Step 6: Preserve explicit matches in local reranker**

In `LocalRecommendationReranker.fallbackResult`, replace:

```java
        List<LlmCandidateDishVo> ranked = pickDistinctCategories(sorted, request.limit());
```

with:

```java
        List<LlmCandidateDishVo> ranked = pickExplicitThenDistinctCategories(sorted, request.limit(), request.explicitMatchDishIds());
```

Add helper:

```java
    private List<LlmCandidateDishVo> pickExplicitThenDistinctCategories(
            List<LlmCandidateDishVo> sorted,
            int limit,
            Set<Long> explicitMatchDishIds
    ) {
        List<LlmCandidateDishVo> ranked = new ArrayList<>();
        Set<Long> usedIds = new LinkedHashSet<>();
        Set<String> usedCategories = new LinkedHashSet<>();
        for (LlmCandidateDishVo candidate : sorted) {
            if (ranked.size() >= limit) {
                return ranked;
            }
            if (explicitMatchDishIds.contains(candidate.getDishId()) && usedIds.add(candidate.getDishId())) {
                ranked.add(candidate);
                usedCategories.add(categoryKey(candidate));
            }
        }
        for (LlmCandidateDishVo candidate : sorted) {
            if (ranked.size() >= limit) {
                break;
            }
            if (usedIds.contains(candidate.getDishId())) {
                continue;
            }
            String categoryKey = categoryKey(candidate);
            if (usedCategories.contains(categoryKey)) {
                continue;
            }
            ranked.add(candidate);
            usedIds.add(candidate.getDishId());
            usedCategories.add(categoryKey);
        }
        return ranked;
    }
```

- [ ] **Step 7: Mark explicit candidates in OpenAI prompt**

In `OpenAiCompatibleRecommendationReranker.candidatePayload`, add a `Set<Long>` parameter and emit:

```java
        payload.put("explicitMatch", explicitMatchDishIds.contains(candidate.getDishId()));
```

Update caller:

```java
        payload.put("candidates", request.candidates().stream()
                .map(candidate -> candidatePayload(candidate, request.explicitMatchDishIds()))
                .toList());
```

- [ ] **Step 8: Preserve explicit fallback in OpenAI parser**

When the model returns fewer usable ids, ensure the local fill step sorts explicit matches first:

```java
                .sorted(Comparator
                        .comparing((LlmCandidateDishVo candidate) -> request.explicitMatchDishIds().contains(candidate.getDishId())).reversed()
                        .thenComparingDouble(LlmCandidateDishVo::getSoftScore).reversed()
                        .thenComparing(candidate -> candidate.getScore() == null ? BigDecimal.ZERO : candidate.getScore(), Comparator.reverseOrder()))
```

- [ ] **Step 9: Run reranker tests**

Run:

```powershell
cd backend
mvn -Dtest=LocalRecommendationRerankerTest,OpenAiCompatibleRecommendationRerankerTest test
```

Expected: all tests pass.

- [ ] **Step 10: Commit**

```powershell
git add backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/RecommendationReranker.java `
        backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationReranker.java `
        backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java `
        backend/src/test/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationRerankerTest.java `
        backend/src/test/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationRerankerTest.java `
        backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationService.java
git commit -m "feat: preserve explicit recommendation matches"
```

### Task 5: Full Verification And Regression Pass

**Files:**
- Modify only if a verification failure points to a specific defect in files touched by Tasks 1-4.

- [ ] **Step 1: Run focused recommendation tests**

Run:

```powershell
cd backend
mvn -Dtest=ConversationIntentMergerTest,DishCandidateFilterServiceTest,LlmRecommendationServiceVectorRecallTest,LocalRecommendationRerankerTest,OpenAiCompatibleRecommendationRerankerTest,LlmRecommendationServiceSecurityTest test
```

Expected: all listed tests pass.

- [ ] **Step 2: Run broader backend test suite**

Run:

```powershell
cd backend
mvn test
```

Expected: backend test suite passes. If unrelated existing tests fail, capture the failing class and error message before changing anything.

- [ ] **Step 3: Inspect final diff**

Run:

```powershell
git diff --stat
git diff -- backend/src/main/java/com/eatnow/backend/llmrecommendation backend/src/test/java/com/eatnow/backend/llmrecommendation backend/src/main/resources/mapper/LlmRecommendationMapper.xml
```

Expected: diff is limited to the planned backend recommendation files.

- [ ] **Step 4: Commit verification fixes if any**

Only run this if Step 1 or Step 2 required code changes:

```powershell
git add backend/src/main/java/com/eatnow/backend/llmrecommendation `
        backend/src/test/java/com/eatnow/backend/llmrecommendation `
        backend/src/main/resources/mapper/LlmRecommendationMapper.xml
git commit -m "test: verify multi-turn recommendation intent"
```

## Self-Review

Spec coverage:

- Conversation state persistence: Task 2 and Task 3.
- Effective intent before recall: Task 1 and Task 3.
- Confirmation and continuation behavior: Task 1 and Task 3.
- Protected lexical recall: Task 2 and Task 3.
- Diversity letting explicit matches win: Task 4.
- Mongo read/write graceful degradation: Task 3 keeps current `try/catch` style for load/save and tests state save path.
- Frontend unchanged: no frontend files are in this plan.

No placeholder terms remain in implementation steps. Method names and constructor changes are carried through all affected tasks.
