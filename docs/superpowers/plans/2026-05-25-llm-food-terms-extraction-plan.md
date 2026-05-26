# LLM Food Terms Extraction Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let LLM extract food terms from user messages and persist them into ConversationIntentState for next-turn recall.

**Architecture:** Add `foodTerms` field to `RerankResult`, have `OpenAiCompatibleRecommendationReranker` parse it from LLM JSON response, merge it into `ConversationIntentState.explicitFoodTerms` in the service layer after rerank. Regex terms and LLM terms merge via Set union. Fallback reranker returns empty list.

**Tech Stack:** Java 17, Spring Boot 3.5, Jackson ObjectMapper, Lombok

---

### Task 1: Add `foodTerms` field to `RerankResult` record

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/RecommendationReranker.java:39-50`

- [ ] **Step 1: Add `foodTerms` field with compact constructor**

Replace the `RerankResult` record (lines 39-50) with:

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
        List<String> foodTerms
) {
    public RerankResult {
        foodTerms = foodTerms == null ? List.of() : List.copyOf(foodTerms);
    }
}
```

This adds the 10th component with a defensive compact constructor. All existing call sites that pass 9 arguments will now get a compile error, forcing us to explicitly pass `foodTerms` everywhere.

- [ ] **Step 2: Verify compilation breaks (expected)**

Run: `cd backend && mvn compile -pl . 2>&1 | grep -c "constructor.*cannot be applied"`
Expected: compilation errors in `LocalRecommendationReranker.java` and `OpenAiCompatibleRecommendationReranker.java` — fixed in next tasks.

### Task 2: Update `LocalRecommendationReranker` call sites

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationReranker.java:32-42`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationReranker.java:60-71`

- [ ] **Step 1: Add `List.of()` to `askFallbackResult` RerankResult constructor**

In `askFallbackResult()` (lines 32-42), add `List.of()` as the 10th argument:

```java
public RerankResult askFallbackResult(RerankRequest request, String reply) {
    return new RerankResult(
            ACTION_ASK,
            reply,
            List.of(),
            Map.of(),
            null,
            request.profile() == null ? null : request.profile().getLongTermMemory(),
            request.profile() == null ? null : request.profile().getShortTermMemory(),
            true,
            "未触发推荐，已返回本地追问。",
            List.of()
    );
}
```

- [ ] **Step 2: Add `List.of()` to `fallbackResult` RerankResult constructor**

In `fallbackResult()` (lines 60-71), add `List.of()` as the 10th argument:

```java
return new RerankResult(
        ACTION_RECOMMEND,
        buildReply(ranked, fallbackReason),
        ranked,
        reasons,
        buildConversationSummary(request),
        request.profile() == null ? null : request.profile().getLongTermMemory(),
        request.profile() == null ? null : request.profile().getShortTermMemory(),
        true,
        fallbackReason,
        List.of()
);
```

- [ ] **Step 3: Verify LocalRecommendationReranker compiles**

Run: `cd backend && mvn compile -pl . 2>&1 | grep "LocalRecommendationReranker"`
Expected: no errors for this file.

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/RecommendationReranker.java \
        backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationReranker.java
git commit -m "feat: add foodTerms field to RerankResult record

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

### Task 3: Update `OpenAiCompatibleRecommendationReranker` to extract and pass foodTerms

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java:177-212` (systemPrompt)
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java:278-287` (parseMemory)
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java:323-324` (MemoryPayload)
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java:89-174` (parseModelResult, two RerankResult constructors)

- [ ] **Step 1: Update `MemoryPayload` record to include foodTerms**

Replace the `MemoryPayload` record (lines 323-324):

```java
private record MemoryPayload(
        String conversationSummary,
        String longTermMemory,
        String shortTermMemory,
        List<String> foodTerms
) {}
```

- [ ] **Step 2: Update `parseMemory` to extract foodTerms**

Replace the `parseMemory` method (lines 278-287):

```java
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
```

- [ ] **Step 3: Update `parseModelResult` ASK path to pass foodTerms**

In `parseModelResult()`, the ASK branch (lines 106-116) constructs a `RerankResult`. Add `memory.foodTerms()` as the 10th argument:

```java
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
```

- [ ] **Step 4: Update `parseModelResult` RECOMMEND path to pass foodTerms**

The RECOMMEND return (lines 163-173) also constructs `RerankResult`. Add `memory.foodTerms()` as the 10th argument:

```java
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
```

- [ ] **Step 5: Update `systemPrompt` to include foodTerms extraction instructions**

Update the system prompt JSON example and add extraction instructions. Find the JSON format section at the end of `systemPrompt()` (around line 209-211) and replace:

```
返回严格JSON，不要带markdown代码块标记：
{"action":"ASK|RECOMMEND","reply":"简短的中文回复","items":[{"dishId":123,"reason":"简短的推荐理由"}],"memory":{"conversationSummary":"一句话摘要","longTermMemory":"长期口味记忆","shortTermMemory":"当前临时状态"}}
```

With:

```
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
```

- [ ] **Step 6: Verify OpenAiCompatibleRecommendationReranker compiles**

Run: `cd backend && mvn compile -pl . 2>&1 | grep "OpenAiCompatible"`
Expected: no errors for this file.

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java
git commit -m "feat: extract foodTerms from LLM response in reranker

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

### Task 4: Merge LLM foodTerms into ConversationIntentState in service layer

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationService.java:153-179`

- [ ] **Step 1: Add foodTerms merge logic after rerank**

Insert between the rerank call (line 153) and the `saveConversation` call (line 170). Add after line 153 (the rerank result block):

```java
List<String> llmFoodTerms = rerankResult.foodTerms();
if (llmFoodTerms != null && !llmFoodTerms.isEmpty()) {
    llmFoodTerms.stream()
            .filter(term -> term.length() <= 10)
            .limit(5)
            .forEach(term -> finalEffectiveIntent.updatedState().getExplicitFoodTerms().add(term));
}
```

Place this right after `RecommendationReranker.RerankResult rerankResult = reranker.rerank(...)` block (after line 153) and before `List<LlmRecommendationItemVo> recommendations = ...` (line 155).

- [ ] **Step 2: Verify LlmRecommendationService compiles**

Run: `cd backend && mvn compile -pl . 2>&1 | grep -E "BUILD|ERROR"`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationService.java
git commit -m "feat: merge LLM foodTerms into conversation state for next-turn recall

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>"
```

### Task 5: Run all tests and verify no regression

- [ ] **Step 1: Run full LLM recommendation test suite**

```bash
cd backend && mvn test -pl . -Dtest="com.eatnow.backend.llmrecommendation.**" -DfailIfNoTests=false 2>&1 | tail -30
```

Expected: All tests pass. Tests run: at least 22 (14 ConversationIntentMergerTest + 3 LocalReranker + 4 OpenAIReranker + 1 Security).

- [ ] **Step 2: Verify specific test files pass individually**

```bash
cd backend && mvn test -pl . -Dtest="com.eatnow.backend.llmrecommendation.intent.ConversationIntentMergerTest" 2>&1 | tail -10
```

Expected: Tests run: 14, Failures: 0, Errors: 0

```bash
cd backend && mvn test -pl . -Dtest="com.eatnow.backend.llmrecommendation.rerank.OpenAiCompatibleRecommendationRerankerTest" 2>&1 | tail -10
```

Expected: Tests run: 4, Failures: 0, Errors: 0

- [ ] **Step 3: Final commit for verification**

```bash
git add -A
git diff --cached --stat
# Only commit if there are test changes or verification artifacts
```
