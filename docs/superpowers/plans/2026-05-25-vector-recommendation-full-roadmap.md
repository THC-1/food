# Vector Recommendation Full Roadmap Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Complete EatNow's vector-enhanced AI dish recommendation flow from real dish indexing through semantic recall, hard-filter fusion, and final LLM reranking.

**Architecture:** Qdrant remains a semantic recall store only. Hard conditions such as price, dietary restrictions, availability, merchant approval, and canteen/stall status stay in MySQL/business rules. The final recommendation flow should parse user intent, merge conversation constraints with profile preferences, use Qdrant to recall semantically relevant dish IDs, fetch full dish data from MySQL, then pass a curated candidate list into the existing LLM reranker.

**Tech Stack:** Spring Boot 3.5, Java 17, MyBatis Plus, MySQL, Qdrant HTTP API on `localhost:6333`, Alibaba Cloud DashScope OpenAI-compatible `text-embedding-v4`, JUnit 5, AssertJ.

---

## Completed Work

### Branch And Scope

- Created branch `codex/qdrant-vector-config`.
- Kept the work focused on vector configuration and dev-verifiable vector recall.
- Did not connect vector recall to the production AI recommendation endpoint yet.
- Did not change frontend recommendation behavior.

### Configuration Skeleton

Files created:
- `backend/src/main/java/com/eatnow/backend/config/VectorProperties.java`
- `backend/src/main/java/com/eatnow/backend/config/EmbeddingProperties.java`
- `backend/src/main/java/com/eatnow/backend/config/RecommendationIntentProperties.java`
- `backend/src/main/java/com/eatnow/backend/config/QdrantConfig.java`
- `backend/src/main/java/com/eatnow/backend/config/QdrantCollectionClient.java`
- `backend/src/main/java/com/eatnow/backend/config/HttpQdrantCollectionClient.java`
- `backend/src/main/java/com/eatnow/backend/config/QdrantCollectionInitializer.java`
- `backend/src/main/resources/vector-config.example.properties`

Implemented behavior:
- Qdrant defaults to `http://localhost:6333`.
- Collection defaults to `eatnow_dishes`.
- Vector size is `1024`.
- Distance is `Cosine`.
- Backend can auto-create or validate the collection at startup.
- Vector support is disabled by default in code and enabled in local ignored `application.properties`.
- Dev endpoints are disabled by default in code and enabled in local ignored `application.properties`.
- Aliyun embedding config uses:
  - `text-embedding-v4`
  - `https://dashscope.aliyuncs.com/compatible-mode/v1`
  - API key from local ignored config or environment.

Tests created:
- `backend/src/test/java/com/eatnow/backend/config/VectorConfigurationPropertiesTest.java`
- `backend/src/test/java/com/eatnow/backend/config/QdrantCollectionInitializerTest.java`

### Minimal Vector Indexing Flow

Files created:
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorDocument.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorTextBuilder.java`
- `backend/src/main/java/com/eatnow/backend/vector/EmbeddingClient.java`
- `backend/src/main/java/com/eatnow/backend/vector/EmbeddingConfig.java`
- `backend/src/main/java/com/eatnow/backend/vector/AliyunEmbeddingClient.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorStore.java`
- `backend/src/main/java/com/eatnow/backend/vector/QdrantDishVectorStore.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorIndexService.java`

Implemented behavior:
- Builds stable LF-separated vector text from:
  - dish name
  - category name
  - description
  - tags
- Calls Aliyun OpenAI-compatible `/embeddings`.
- Validates returned vector size against configured `1024`.
- Upserts vectors into Qdrant with minimal payload:
  - `dishId`
  - `categoryId`
  - `dishName`
  - `categoryName`
  - `tags`
  - `vectorText`

Tests created:
- `backend/src/test/java/com/eatnow/backend/vector/DishVectorTextBuilderTest.java`
- `backend/src/test/java/com/eatnow/backend/vector/AliyunEmbeddingClientTest.java`
- `backend/src/test/java/com/eatnow/backend/vector/DishVectorIndexServiceTest.java`

### Development Verification Loop

Files created:
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorSourceRow.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorDocumentAssembler.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorDocumentRepository.java`
- `backend/src/main/java/com/eatnow/backend/vector/MyBatisDishVectorDocumentRepository.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorSyncService.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorSearchResult.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorSearchService.java`
- `backend/src/main/java/com/eatnow/backend/vector/DishVectorDevController.java`

Files modified:
- `backend/src/main/java/com/eatnow/backend/dish/mapper/DishMapper.java`
- `backend/src/main/resources/mapper/DishMapper.xml`
- `backend/src/main/java/com/eatnow/backend/config/SecurityConfig.java`

Implemented behavior:
- Queries real indexable dishes from MySQL.
- Includes only dishes where:
  - merchant is approved
  - merchant is open
  - stall is open
  - canteen is open
  - dish is `ON_SALE`
- Joins category and active tags.
- Groups mapper rows into one `DishVectorDocument` per dish.
- Deduplicates tags while preserving order.
- Adds dev-only endpoints:
  - `POST /api/v1/dev/vector/dishes/rebuild`
  - `GET /api/v1/dev/vector/dishes/search?q=...&limit=10`
- Search flow embeds the query and calls Qdrant `POST /collections/{collection}/points/search`.

Tests created:
- `backend/src/test/java/com/eatnow/backend/vector/DishVectorDocumentAssemblerTest.java`
- `backend/src/test/java/com/eatnow/backend/vector/DishVectorSyncServiceTest.java`
- `backend/src/test/java/com/eatnow/backend/vector/DishVectorSearchServiceTest.java`

### Current Verification

Latest verified command:

```powershell
cd D:\Java_study\EatNow\backend
mvn test
```

Latest result:
- 72 tests run
- 0 failures
- 0 errors

Current local manual verification commands:

```powershell
cd D:\Java_study\EatNow\backend
mvn spring-boot:run
```

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/v1/dev/vector/dishes/rebuild" | ConvertTo-Json -Depth 8
```

```powershell
$q = [uri]::EscapeDataString("想吃清淡点有汤的")
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/dev/vector/dishes/search?q=$q&limit=10" | ConvertTo-Json -Depth 8
```

---

## Remaining Work For Complete Production Flow

### Task 1: Harden Dish Vector Synchronization

**Goal:** Make dish vector indexing reliable enough for production data updates.

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/vector/DishVectorSyncService.java`
- Modify: `backend/src/main/java/com/eatnow/backend/vector/QdrantDishVectorStore.java`
- Modify: `backend/src/main/java/com/eatnow/backend/dish/service/DishManageService.java`
- Test: `backend/src/test/java/com/eatnow/backend/vector/DishVectorSyncServiceTest.java`

Steps:
- [ ] Add batch indexing support so rebuild does not call embedding one dish at a time forever when data grows.
- [ ] Add per-dish failure reporting: `indexedCount`, `failedCount`, and failed dish IDs.
- [ ] Add a delete/deactivate path for dishes that are deleted, unavailable, or no longer indexable.
- [ ] Decide whether dish create/update/status changes should trigger immediate vector refresh or mark a pending sync flag.
- [ ] Keep the dev rebuild endpoint, but treat it as an operational repair tool rather than the only sync mechanism.

Acceptance:
- Rebuild returns enough detail to diagnose partial failures.
- Deleted or off-sale dishes do not keep appearing in vector results.
- Existing unit tests still pass.

### Task 2: Add Query Intent Parsing And Preference Merge

**Goal:** Convert natural user input into hard filters plus semantic query text.

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/RecommendationIntent.java`
- Create: `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/RecommendationIntentParser.java`
- Create: `backend/src/main/java/com/eatnow/backend/llmrecommendation/intent/UserPreferenceMerger.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/intent/RecommendationIntentParserTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/intent/UserPreferenceMergerTest.java`

Steps:
- [x] Parse price constraints such as `20元以内`, `不要超过十五`, and `十几块`.
- [x] Parse dietary exclusions such as `不要香菜`, `不吃牛肉`, `不吃辣`.
- [x] Parse spice and taste hints without over-converting vague language into hard filters.
- [x] Preserve fuzzy user intent as semantic query text.
- [x] Merge constraints in this priority:
  1. current conversation explicit constraints
  2. database user preferences
  3. no hard filter, semantic query only
- [x] Add tests proving conversation overrides profile preferences.

Acceptance:
- `最近胃不舒服，20元以内，别太辣，想吃热乎的` yields max price, spice constraint, and semantic text around warm/light/easy digestion.
- Vague text like `没胃口` enriches semantic query but does not invent a hard dietary ban.

### Task 3: Build Candidate Hard Filter Query

**Goal:** Use MySQL to enforce business rules before or after vector recall.

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/DishCandidateFilterService.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/mapper/LlmRecommendationMapper.java`
- Modify: `backend/src/main/resources/mapper/LlmRecommendationMapper.xml`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/DishCandidateFilterServiceTest.java`

Steps:
- [x] Represent hard filters as a typed object instead of passing raw strings.
- [x] Enforce price range in SQL.
- [x] Enforce availability in SQL.
- [x] Enforce canteen/stall/merchant constraints in SQL.
- [x] Enforce dietary exclusions using available tags and description fields where possible.
- [x] Return candidate dish IDs for Qdrant filtering or post-filtering.

Acceptance:
- Price and availability are never decided by Qdrant similarity.
- A query with max price excludes dishes over that price even if their vector score is high.

### Task 4: Add Vector Recall Service For Recommendations

**Goal:** Provide a production service that turns semantic query text into candidate dish IDs.

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/VectorDishRecallService.java`
- Modify: `backend/src/main/java/com/eatnow/backend/vector/DishVectorStore.java`
- Modify: `backend/src/main/java/com/eatnow/backend/vector/QdrantDishVectorStore.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/VectorDishRecallServiceTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/vector/QdrantDishVectorStoreTest.java`

Steps:
- [x] Accept semantic query text and optional allowed dish IDs.
- [x] Embed the query using `EmbeddingClient`.
- [x] Search Qdrant with `topK` and `minScore`.
- [x] If Qdrant allowed-ID filtering is practical, apply it in Qdrant.
- [x] If allowed-ID filtering is too large, search a larger `topN` and post-filter in Java.
- [x] Return ordered dish IDs plus vector scores.

Acceptance:
- Vector recall can be tested without invoking the final LLM reranker.
- Recall results include scores for later fusion.

### Task 5: Fuse SQL Candidates, Vector Recall, And Existing Local Scoring

**Goal:** Combine semantic recall with existing scoring and diversity logic.

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationService.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationScoringService.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationDiversitySampler.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/mapper/LlmRecommendationMapper.java`
- Modify: `backend/src/main/resources/mapper/LlmRecommendationMapper.xml`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/vo/LlmCandidateDishVo.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationServiceSecurityTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationScoringServiceTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationServiceVectorRecallTest.java`

Steps:
- [x] Keep SQL/business rule filtering as the hard gate.
- [x] Add vector score as a candidate feature.
- [x] Preserve category diversity logic.
- [x] Preserve fallback behavior when vector recall returns too few dishes.
- [x] Preserve local recommendation behavior when vector config is disabled.

Acceptance:
- Turning `eatnow.vector.enabled=false` returns the current recommendation behavior.
- Turning it on uses vector recall without bypassing price, availability, and dietary rules.

### Task 6: Feed Vector Candidates Into Existing LLM Reranker

**Goal:** Let the existing LLM reranker produce final order and natural-language reasons from vector-enhanced candidates.

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationReranker.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/vo/LlmCandidateDishVo.java`
- Modify: `backend/src/main/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationService.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/rerank/LocalRecommendationRerankerTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/rerank/OpenAiCompatibleRecommendationRerankerTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/llmrecommendation/service/LlmRecommendationServiceVectorRecallTest.java`

Steps:
- [x] Add vector score and semantic match text to candidate payload only if useful.
- [x] Keep prompts strict: LLM may rank and explain, but may not invent dishes or override hard filters.
- [x] Add tests that LLM fallback/local reranker still works without vector metadata.

Acceptance:
- Final response remains compatible with the current frontend.
- Reasons can mention semantic fit in a controlled way, such as light, warm, soup, sour-sweet, or high-protein.

### Task 7: Replace Dev Endpoints With Operational/Admin Controls

**Goal:** Avoid leaving public dev tools in production.

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/vector/DishVectorDevController.java`
- Modify: `backend/src/main/java/com/eatnow/backend/config/SecurityConfig.java`
- Create or modify admin controller/service files depending on existing admin conventions.
- Test: controller security tests for vector rebuild access.

Steps:
- [ ] Keep dev endpoints disabled by default.
- [ ] Add admin-only rebuild endpoint or scheduled job.
- [ ] Require authentication and admin role for rebuild in non-local environments.
- [ ] Consider adding a dry-run endpoint that returns how many dishes would be indexed.

Acceptance:
- Public users cannot trigger rebuild.
- Local development can still manually test semantic recall.

### Task 8: Observability And Failure Handling

**Goal:** Make vector recommendation diagnosable.

**Files:**
- Modify vector services and recommendation services.
- Add tests around fallback behavior.

Steps:
- [ ] Log rebuild counts and failures.
- [ ] Log Qdrant connection failures without exposing API keys.
- [ ] Add graceful fallback when embedding or Qdrant is temporarily unavailable.
- [ ] Track whether a recommendation response used vector recall or fallback recall.

Acceptance:
- A Qdrant outage does not break all recommendations if fallback is enabled.
- Logs identify whether failure is embedding, Qdrant, MySQL, or LLM rerank.

### Task 9: End-To-End Manual QA

**Goal:** Validate real user-facing recommendation quality before production wiring is considered done.

Steps:
- [ ] Rebuild dish vectors.
- [ ] Test direct vector search:
  - `想吃清淡点有汤的`
  - `今天想吃酸甜开胃的`
  - `健身后想补蛋白但别太油`
  - `20元以内，不要香菜，吃点热乎的`
- [ ] Test official recommendation endpoint with vector enabled.
- [ ] Test official recommendation endpoint with vector disabled.
- [ ] Compare result quality and confirm no hard filters are violated.

Acceptance:
- Semantic matches are visibly better than keyword-only search.
- Hard constraints are never violated.
- LLM reasons remain grounded in real candidate dish data.

---

## Current Non-Goals

- Do not store prices as vector semantics.
- Do not let Qdrant decide final recommendation.
- Do not let LLM override hard filters.
- Do not require frontend changes until the backend response contract changes.
- Do not expose API keys in committed files or documentation.

## Recommended Next Step

Run the current dev loop with real data:

```powershell
cd D:\Java_study\EatNow\backend
mvn spring-boot:run
```

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/v1/dev/vector/dishes/rebuild" | ConvertTo-Json -Depth 8
```

```powershell
$q = [uri]::EscapeDataString("想吃清淡点有汤的")
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/dev/vector/dishes/search?q=$q&limit=10" | ConvertTo-Json -Depth 8
```

After this produces reasonable results, implement Task 2 and Task 3 before wiring vector recall into the official AI recommendation endpoint.
