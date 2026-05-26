# Merchant Settlement Frontend Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Add backend read APIs for settlement account/ledger, then build merchant-facing settlement display in the mini-program frontend.

**Architecture:** Follow existing patterns — `MerchantStatisticsController` style for backend controllers, existing merchant page patterns for frontend.

**Tech Stack:** Spring Boot, MyBatis-Plus, uni-app (Vue), existing `services/merchant.js` API module.

---

## File Structure

- Create `backend/src/main/java/com/eatnow/backend/merchant/vo/SettlementAccountVo.java`
- Create `backend/src/main/java/com/eatnow/backend/merchant/vo/SettlementLedgerVo.java`
- Create `backend/src/main/java/com/eatnow/backend/merchant/controller/MerchantSettlementController.java`
- Modify `backend/src/main/java/com/eatnow/backend/merchant/service/MerchantSettlementService.java`
- Modify `backend/src/main/java/com/eatnow/backend/merchant/mapper/MerchantSettlementLedgerMapper.java`
- Create `backend/src/main/resources/mapper/MerchantSettlementLedgerMapper.xml`
- Modify `frontend-MiniProgram/pages/merchant/index/index.vue`
- Create `frontend-MiniProgram/pages/merchant/settlement/index.vue`
- Modify `frontend-MiniProgram/pages.json`
- Modify `frontend-MiniProgram/services/merchant.js`

## Task 1: Backend Settlement Read APIs

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/merchant/vo/SettlementAccountVo.java`
- Create: `backend/src/main/java/com/eatnow/backend/merchant/vo/SettlementLedgerVo.java`
- Create: `backend/src/main/java/com/eatnow/backend/merchant/controller/MerchantSettlementController.java`
- Modify: `backend/src/main/java/com/eatnow/backend/merchant/service/MerchantSettlementService.java`
- Modify: `backend/src/main/java/com/eatnow/backend/merchant/mapper/MerchantSettlementLedgerMapper.java`
- Create: `backend/src/main/resources/mapper/MerchantSettlementLedgerMapper.xml`

**Requirements:**

1. `SettlementAccountVo` — fields: `availableBalance` (BigDecimal), `totalSettledAmount` (BigDecimal). Use `@Data`.

2. `SettlementLedgerVo` — fields: `orderNo` (String), `dishName` (String), `payAmount` (BigDecimal), `settlementAmount` (BigDecimal), `balanceAfter` (BigDecimal), `settledAt` (LocalDateTime). Use `@Data`.

3. `MerchantSettlementLedgerMapper` — add method:
   ```java
   List<SettlementLedgerVo> selectLedgerPage(@Param("merchantId") Long merchantId, @Param("offset") long offset, @Param("size") int size);
   ```

4. `MerchantSettlementLedgerMapper.xml` — new MyBatis XML file. SQL:
   ```sql
   SELECT
       msl.amount AS settlementAmount,
       msl.balance_after AS balanceAfter,
       msl.settled_at AS settledAt,
       mo.order_no AS orderNo,
       mo.dish_name AS dishName,
       mo.pay_amount AS payAmount
   FROM merchant_settlement_ledger msl
   INNER JOIN meal_order mo ON mo.id = msl.order_id
   WHERE msl.merchant_id = #{merchantId}
   ORDER BY msl.settled_at DESC, msl.id DESC
   LIMIT #{offset}, #{size}
   ```

5. `MerchantSettlementService` — add two methods:
   - `getAccount(Long merchantId)` — returns `SettlementAccountVo`. Query `merchant_settlement_account` by merchantId. If no account exists, return zero-balance default.
   - `getLedger(Long merchantId, int page, int size)` — returns paginated `List<SettlementLedgerVo>`. Compute offset from page/size, call mapper.

6. `MerchantSettlementController` — follow `MerchantStatisticsController` pattern:
   - Inject `MerchantSettlementService` and `MerchantMapper` (for merchant identity resolution).
   - `GET /api/v1/merchant/settlement/account` → resolve current merchant, call service, return `ApiResponse.success(vo)`.
   - `GET /api/v1/merchant/settlement/ledger?page=1&size=20` → resolve current merchant, call service with page/size, return `ApiResponse.success(list)`.
   - Merchant identity resolution: copy the pattern from `MerchantStatisticsService.getCurrentMerchantId()` — use `SecurityUtils.requireRole(RoleCode.MERCHANT)`, look up merchant by userId, validate approved/not disabled.

**Context:** The existing `MerchantSettlementService` already has `MerchantSettlementAccountMapper` and `MerchantSettlementLedgerMapper` injected. The `settleCompletedOrder` method handles null merchant/amount gracefully. The account table uses `uk_merchant_settlement_account_merchant` unique constraint on `merchant_id`.

**Tests:** Not required for this task (query-only controllers following established patterns). Run existing tests to verify no regression: `cd backend && ./mvnw -Dtest=MerchantSettlementServiceTest,OrderCompletionServiceTest test`

## Task 2: Frontend Settlement Balance Card on Workbench

**Files:**
- Modify: `frontend-MiniProgram/services/merchant.js`
- Modify: `frontend-MiniProgram/pages/merchant/index/index.vue`

**Requirements:**

1. `services/merchant.js` — add two functions following existing patterns (auth header, error handling via `request.js`):
   ```js
   export function fetchSettlementAccount() {
     return request.get('/api/v1/merchant/settlement/account', {}, { auth: true })
   }
   export function fetchSettlementLedger(page = 1, size = 20) {
     return request.get('/api/v1/merchant/settlement/ledger', { page, size }, { auth: true })
   }
   ```

2. `pages/merchant/index/index.vue` — in the existing stats/metric grid section, add a new card:
   - Display "可提现余额" label
   - Show `availableBalance` value formatted to 2 decimal places with ¥ prefix
   - Add `@click` handler that navigates to `/pages/merchant/settlement/index`
   - Fetch settlement account data in the existing `onLoad`/`onShow` lifecycle alongside other overview data
   - Handle the case where account API returns zero (new merchant, no settlements yet)

**Context:** The workbench page (`pages/merchant/index/index.vue`) already has a stats grid showing dishCount, viewCount, favoriteCount, reviewCount, averageScore, todayRecommendClickCount, pendingFeedbackCount. Use the same visual card style. The page already imports from `services/merchant.js` and calls `fetchMerchantOverview()` on load.

## Task 3: Frontend Settlement Detail Page

**Files:**
- Create: `frontend-MiniProgram/pages/merchant/settlement/index.vue`
- Modify: `frontend-MiniProgram/pages.json`

**Requirements:**

1. `pages.json` — add route entry:
   ```json
   {
     "path": "pages/merchant/settlement/index",
     "style": {
       "navigationBarTitleText": "结算明细"
     }
   }
   ```

2. `pages/merchant/settlement/index.vue` — full page with:
   - **Header summary area**: shows availableBalance (large font, ¥ formatted) and totalSettledAmount (smaller label below or beside)
   - **Ledger list**: `<scroll-view>` with `@scrolltolower` for load-more pagination
   - Each list item shows: orderNo, dishName, payAmount (labelled "实付"), settlementAmount (labelled "结算金额"), balanceAfter (labelled "结算后余额"), settledAt (formatted datetime)
   - Pull-to-refresh via `onPullDownRefresh` or `<scroll-view refresher-enabled>`
   - Page-based pagination: tracks `page` state, appends new items, sets `hasMore` flag
   - Empty state: show "暂无结算记录" when list is empty
   - Loading state during initial fetch

**Context:** Follow existing merchant page patterns in `frontend-MiniProgram/pages/merchant/`. The app uses uni-app framework. Existing pages use `<scroll-view>`, Vue 3 Composition API style, and import from `@/services/merchant.js`. Settlement time comes from backend as ISO string, format with `new Date().toLocaleString()` or similar for display.
