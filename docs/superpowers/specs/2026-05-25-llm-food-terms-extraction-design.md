# LLM Food Terms Extraction for Multi-Turn Recommendation

## Problem

The recommendation system relies on regex patterns (`WANT_TERM`, `HAS_TERM`) to extract explicit food terms from user messages. These terms drive `protectedDishIds` in the recall phase, ensuring specific dishes enter the candidate set. However, regex cannot cover the full range of natural language expressions ("我要一个炒饭", "辣的炒饭", "来个X"). Every new expression requires a new regex, which is unsustainable.

The LLM already understands natural language perfectly but runs AFTER recall (in the rerank phase), too late to influence candidate selection for the current turn.

## Solution

Let the LLM extract food terms from user messages and persist them into `ConversationIntentState`. These terms feed into the NEXT turn's recall, ensuring the LLM's understanding drives candidate selection across multi-turn conversations.

Regex continues as best-effort for the first turn. LLM fills the gaps for all subsequent turns.

## Data Flow

```
Turn N:
  message → [regex extract] → terms_Regex → recall → scoring → LLM rerank
                                                              ↓
                                          LLM returns foodTerms_LLM
                                                              ↓
                                    state ← terms_Regex ∪ foodTerms_LLM

Turn N+1:
  message → [regex extract] → terms_Regex → recall (state has Turn N's foodTerms)
                                              ↑
                                    protectedDishIds includes LLM-identified dishes
```

## Changes

### 1. `RecommendationReranker.RerankResult` — add `foodTerms` field

```java
record RerankResult(
    String action,
    String reply,
    List<LlmCandidateDishVo> rankedCandidates,
    Map<Long, String> reasons,
    String conversationSummary,
    String longTermMemory,
    String shortTermMemory,
    boolean fallbackUsed,
    String fallbackReason,
    List<String> foodTerms  // NEW
) {
    public RerankResult {
        foodTerms = foodTerms == null ? List.of() : List.copyOf(foodTerms);
    }
    // Keep old constructor for backward compat, default foodTerms to empty
}
```

### 2. `OpenAiCompatibleRecommendationReranker` — parse and pass through

- **System prompt**: Add `"foodTerms"` array to the expected JSON output, with extraction rules
- **`MemoryPayload`**: Add `List<String> foodTerms` field
- **`parseModelResult`**: Parse `foodTerms` from LLM JSON, include in `RerankResult`
- **`parseMemory`**: Parse `foodTerms` from the `memory` JSON node

System prompt addition:

```
【食物术语提取】
- 从用户消息中提取提到的具体菜品名称，填入 foodTerms 数组
- 只提取具体的食物/菜品名（如"炒饭""酸辣粉""鸡排饭""番茄鸡蛋面"）
- 不提取口味描述（辣、清淡、酸甜）
- 不提取食材名称（鸡肉、牛肉）——除非用户明确用它指代菜品
- 不提取泛指词汇（汤、面、饭）——只提取具体的完整菜名
- 用户没有提到具体食物时返回空数组 []
- 在 ASK 和 RECOMMEND 模式下都要提取
```

### 3. `LlmRecommendationService` — merge into state

After rerank, before saveConversation:

```java
List<String> llmFoodTerms = rerankResult.foodTerms();
if (llmFoodTerms != null) {
    llmFoodTerms.stream()
        .filter(term -> term.length() <= 10)
        .limit(5)
        .forEach(term ->
            effectiveIntent.updatedState().getExplicitFoodTerms().add(term));
}
```

Defense: max 10 chars per term, max 5 terms — prevents LLM hallucination from polluting state.

### 4. `LocalRecommendationReranker` — no changes needed

Fallback reranker returns empty `foodTerms`. Regex-extracted terms are already in state.

## Design Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Same-round vs next-round | Next-round | LLM runs after recall; same-round would need extra call |
| Replace vs merge regex terms | Merge | Regex fast-and-accurate for simple patterns, LLM covers the rest |
| ASK mode extraction | Yes | Users mention foods in ASK phase too |
| Defense filtering | Service layer | Keeps reranker pure; service is the integration boundary |

## Test Plan

1. **Unit: `OpenAiCompatibleRecommendationRerankerTest`** — verify `foodTerms` parsed from LLM JSON
2. **Unit: `ConversationIntentMergerTest`** — verify LLM foodTerms merged into state correctly (service layer integration)
3. **Regression**: All 22 existing tests must pass
