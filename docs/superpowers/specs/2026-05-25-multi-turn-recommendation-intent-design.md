# Multi-Turn Recommendation Intent Design

## Goal

Fix the AI dish recommendation chat so it can carry a user's current meal intent across short follow-up messages.

The target failure case is:

- User asks for spicy chicken recommendations.
- User asks whether there is chicken cutlet.
- Assistant asks whether the user means a specific chicken cutlet dish.
- User confirms with "对".
- User then says "推荐一下吧".
- The final recommendation must still preserve the chicken cutlet intent instead of treating "推荐一下吧" as a fresh generic request.

This design keeps the scope narrow: add lightweight short-term conversation intent state before candidate recall. It does not redesign the whole recommendation system, change frontend request payloads, or replace the existing profile memory.

## Current Problem

The backend currently treats each incoming message as the primary source for candidate recall:

1. `LlmRecommendationService` parses `request.getMessage()` into a `RecommendationIntent`.
2. Candidate filtering and vector recall use that current-message intent.
3. Conversation history is only passed to the reranker.
4. The reranker can only choose from already recalled candidates.

This means short follow-ups like "对" and "推荐一下吧" lose the previously discussed entity "鸡排". Once chicken cutlet candidates fail to enter the candidate pool, the reranker cannot restore them.

There is a second-order issue: diversity deduplication favors distinct categories. That works for broad recommendations, but it should not remove explicit user matches such as a dish or food term the user just confirmed.

## Product Behavior

The chat should behave as a continuous meal-selection conversation.

Expected behavior:

- "有鸡排吗？" records "鸡排" as a current explicit food term.
- If the assistant asks "您指的是豪大大鸡排吗？", the conversation records a pending confirmation.
- "对", "是", "没错", "就是", "可以", "好", "嗯", "就这个", "推荐一下吧" confirm or continue the pending/current intent when one exists.
- "推荐一下吧" with no new terms should use the current conversation intent, not become a generic recommendation.
- "不要鸡排了", "换清淡点", "想吃牛肉", "算了随便推荐" should clear or replace stale intent instead of permanently carrying old terms.

## Architecture

Add a lightweight `ConversationIntentState` that is stored in the Mongo conversation document next to existing conversation metadata.

The frontend remains unchanged. It continues sending:

- `conversationId`
- `message`
- `limit`
- optional constraints

Backend flow changes from:

```text
message -> parse current intent -> recall candidates -> rerank
```

to:

```text
load conversation state
parse current message
classify follow-up behavior
merge into effective intent
recall candidates with effective intent
score and rerank
save updated conversation state
```

## Conversation State

Initial minimal state:

```json
{
  "semanticQueryText": "辣的 鸡肉 鸡排",
  "explicitFoodTerms": ["鸡肉", "鸡排"],
  "tasteHints": ["辣"],
  "pendingConfirmation": {
    "type": "DISH_OR_QUERY",
    "text": "豪大大鸡排",
    "sourceQuery": "鸡排"
  },
  "updatedAt": "2026-05-25T12:00:00"
}
```

Field meanings:

- `semanticQueryText`: effective short-term query for this meal.
- `explicitFoodTerms`: user-mentioned food or dish terms that should be protected during recall.
- `tasteHints`: short-term taste needs from this conversation.
- `pendingConfirmation`: the assistant's last unresolved clarification target.
- `updatedAt`: used for debugging and future expiration rules.

This state is short-term conversation state, not long-term user preference. It should not update `user_preference` by itself.

## Effective Intent Rules

Create an effective intent before candidate filtering and vector recall.

Priority order:

1. Current explicit user requirements.
2. Confirmed `pendingConfirmation`.
3. Existing conversation state.
4. Long-term user profile preferences.

Examples:

```text
state: explicitFoodTerms=["鸡排"], semanticQueryText="辣的 鸡肉 鸡排"
message: "推荐一下吧"
effective semantic query: "辣的 鸡肉 鸡排"
recommendationRequested: true
```

```text
state: pendingConfirmation.text="豪大大鸡排", sourceQuery="鸡排"
message: "对"
effective semantic query: "豪大大鸡排 鸡排"
recommendationRequested: true
```

```text
state: explicitFoodTerms=["鸡排"]
message: "不要鸡排了，换清淡点"
effective semantic query: "清淡"
explicitFoodTerms: []
```

## Follow-Up Classification

Add a small rule-based classifier for short continuation messages. It should be deterministic and testable.

Confirmation or continuation terms:

- `对`
- `是`
- `没错`
- `就是`
- `可以`
- `好`
- `嗯`
- `就这个`
- `推荐`
- `推荐一下`
- `推荐一下吧`
- `来一个`
- `选一个`

These only inherit prior state when the conversation state has either:

- a `pendingConfirmation`, or
- non-empty `explicitFoodTerms`, or
- non-empty `semanticQueryText`.

Without prior state, they should continue to behave like generic recommendation triggers.

Replacement or clearing terms:

- `不要...了`
- `不想吃...了`
- `换...`
- `改成...`
- `算了随便`
- a new explicit food term that conflicts with an old one

The first implementation can handle obvious string patterns and leave complex conflict detection to later improvements.

## Candidate Recall Protection

Explicit food terms must influence candidate recall before reranking.

When `explicitFoodTerms` is not empty:

1. Query normal hard-filtered candidates as today.
2. Add a protected lexical recall step for dishes whose name, description, category, merchant, stall, canteen, or active tags contain any explicit food term.
3. Merge protected dish ids ahead of vector results and SQL fillers.
4. Preserve vector scores where present.

Ordering:

```text
protected explicit-term matches
vector recall matches
SQL allowed-id fillers
```

The protected recall still respects hard availability filters:

- dish on sale
- approved/open merchant
- open stall
- open canteen
- request constraints such as canteen, category, tag, and price
- dietary exclusions

## Rerank Diversity Rule

The final reranker should not drop explicit matches merely to satisfy category diversity.

Rule:

- Add explicit-term matched candidates first, up to the requested limit.
- Then fill remaining slots using the existing distinct-category behavior.
- If more explicit matches exist than the limit, rank them by vector score, soft score, rating, and popularity.

This preserves broad recommendation diversity while honoring direct user intent.

## State Update Rules

After each assistant response:

- If the current/effective intent contains explicit food terms, save them in conversation state.
- If a clarification question is returned, save its target as `pendingConfirmation`.
- If the user confirms a pending target, move that target into `semanticQueryText` and clear `pendingConfirmation`.
- If the user clearly rejects or replaces a term, remove that term from `explicitFoodTerms` and rebuild `semanticQueryText`.
- If the recommendation completes, keep the state for follow-up messages in the same conversation.

No frontend state is required in this iteration.

## Error Handling

If Mongo conversation state cannot be loaded or saved:

- The recommendation should continue with the current message, as it does today.
- Log a warning with the conversation id and reason.
- Do not fail the chat response because of state persistence.

If protected lexical recall finds no matching dish:

- Continue with vector and SQL fallback.
- The assistant may still explain that no exact chicken cutlet match was found, but only if the reranker has enough candidate context to say so safely.

## Testing

Backend tests should cover:

- "有鸡排吗？" stores `鸡排` in conversation state.
- With `pendingConfirmation=豪大大鸡排`, message "对" produces effective semantic query containing both `豪大大鸡排` and `鸡排`.
- "推荐一下吧" inherits previous `鸡排` intent when state exists.
- "推荐一下吧" remains a generic recommendation when no state exists.
- "不要鸡排了，换清淡点" removes `鸡排`.
- Protected lexical recall places chicken cutlet dish ids ahead of unrelated vector or popular candidates.
- Rerank diversity does not remove explicit chicken cutlet matches.
- Mongo state read/write failures degrade gracefully.

Manual verification scenario:

```text
用户：辣的，鸡肉有没有什么推荐
系统：推荐鸡肉辣口菜品
用户：有鸡排吗？
系统：有的，您指的是豪大大鸡排吗？
用户：对
系统：推荐结果包含或优先包含豪大大鸡排
用户：推荐一下吧
系统：仍然按鸡排方向推荐，不退回泛推荐
```

## Out of Scope

- Frontend payload changes.
- Long-term memory redesign.
- LLM prompt-only fixes as the primary solution.
- Full natural-language entity resolution for every dish synonym.
- Replacing the vector recall system.
- Changing merchant-side recommendation behavior beyond sharing the same backend chat flow.
