# Dish Vector Minimal Flow Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the smallest backend flow that turns a prepared dish document into embedding text, calls Aliyun `text-embedding-v4`, and upserts the resulting vector to Qdrant.

**Architecture:** Keep the flow independent from recommendation APIs and database synchronization. A `DishVectorTextBuilder` creates stable text from dish name, category, description, and tags; an `EmbeddingClient` returns a 1024-dimensional vector; a `DishVectorStore` writes the vector and minimal payload to Qdrant; `DishVectorIndexService` composes those parts.

**Tech Stack:** Java 17 records/classes, Spring Boot `RestClient`, Qdrant HTTP API, Alibaba OpenAI-compatible `/embeddings` endpoint, JUnit 5, AssertJ.

---

### Task 1: Dish Vector Text Builder

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorDocument.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorTextBuilder.java`
- Test: `backend/src/test/java/com/eatnow/backend/vector/DishVectorTextBuilderTest.java`

- [ ] Write tests proving the builder includes dish name, category, description, and tags while omitting blank fields.
- [ ] Implement the document record and text builder.

### Task 2: Embedding Client Contract

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/vector/EmbeddingClient.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/AliyunEmbeddingClient.java`
- Test: `backend/src/test/java/com/eatnow/backend/vector/AliyunEmbeddingClientTest.java`

- [ ] Write tests for parsing a successful OpenAI-compatible embedding response and rejecting a vector size mismatch.
- [ ] Implement the Aliyun client using `POST {baseUrl}/embeddings` with `model`, `input`, and `dimensions`.

### Task 3: Qdrant Upsert and Index Service

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorStore.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/QdrantDishVectorStore.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorIndexService.java`
- Test: `backend/src/test/java/com/eatnow/backend/vector/DishVectorIndexServiceTest.java`

- [ ] Write tests proving indexing builds text, embeds it, and upserts the vector with dish payload.
- [ ] Implement the store and orchestration service without wiring it into existing recommendation controllers.

### Task 4: Development Verification Loop

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorSourceRow.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorDocumentAssembler.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorDocumentRepository.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/MyBatisDishVectorDocumentRepository.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorSyncService.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorSearchService.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorSearchResult.java`
- Create: `backend/src/main/java/com/eatnow/backend/vector/DishVectorDevController.java`
- Modify: `backend/src/main/java/com/eatnow/backend/dish/mapper/DishMapper.java`
- Modify: `backend/src/main/resources/mapper/DishMapper.xml`
- Modify: `backend/src/main/java/com/eatnow/backend/vector/DishVectorStore.java`
- Modify: `backend/src/main/java/com/eatnow/backend/vector/QdrantDishVectorStore.java`
- Modify: `backend/src/main/java/com/eatnow/backend/config/VectorProperties.java`
- Modify: `backend/src/main/java/com/eatnow/backend/config/SecurityConfig.java`
- Test: `backend/src/test/java/com/eatnow/backend/vector/DishVectorDocumentAssemblerTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/vector/DishVectorSyncServiceTest.java`
- Test: `backend/src/test/java/com/eatnow/backend/vector/DishVectorSearchServiceTest.java`

- [ ] Write tests proving rows are grouped into one document per dish with de-duplicated tags.
- [ ] Write tests proving rebuild indexes every repository document and returns the indexed count.
- [ ] Write tests proving search embeds the query and delegates to the Qdrant store.
- [ ] Add a mapper query for indexable dishes and active tags.
- [ ] Add dev endpoints: `POST /api/v1/dev/vector/dishes/rebuild` and `GET /api/v1/dev/vector/dishes/search?q=...`.
