# Qdrant Vector Config Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the backend configuration skeleton for Qdrant semantic recall and Aliyun `text-embedding-v4` without changing recommendation business behavior.

**Architecture:** Use Spring Boot configuration properties for vector search, embedding, and recommendation intent settings. Use Qdrant's HTTP API on local port `6333` through Spring `RestClient` to auto-create or validate the dish vector collection at startup.

**Tech Stack:** Java 17, Spring Boot 3.5, `RestClient`, JUnit 5, AssertJ.

---

### Task 1: Configuration Properties

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/config/VectorProperties.java`
- Create: `backend/src/main/java/com/eatnow/backend/config/EmbeddingProperties.java`
- Create: `backend/src/main/java/com/eatnow/backend/config/RecommendationIntentProperties.java`
- Test: `backend/src/test/java/com/eatnow/backend/config/VectorConfigurationPropertiesTest.java`

- [ ] Add tests for defaults: Qdrant URL `http://localhost:6333`, collection `eatnow_dishes`, vector size `1024`, distance `Cosine`, embedding model `text-embedding-v4`, and conversation preference override enabled.
- [ ] Implement the three property classes with validation annotations and conservative defaults.
- [ ] Run the property test and confirm it passes.

### Task 2: Qdrant Collection Initializer

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/config/QdrantCollectionInitializer.java`
- Test: `backend/src/test/java/com/eatnow/backend/config/QdrantCollectionInitializerTest.java`

- [ ] Add tests proving disabled vector config skips HTTP calls, missing collections are created, matching collections pass validation, and mismatched vector size fails startup.
- [ ] Implement a startup initializer using Qdrant HTTP endpoints: `GET /collections/{name}/exists`, `GET /collections/{name}`, and `PUT /collections/{name}`.
- [ ] Run the initializer test and confirm it passes.

### Task 3: Application Properties

**Files:**
- Modify: `backend/src/main/resources/application.properties`

- [ ] Add non-secret defaults for vector search, Aliyun embedding, and recommendation intent parsing.
- [ ] Keep API keys environment-based and empty by default.
- [ ] Run backend tests relevant to the changed configuration.
