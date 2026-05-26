# Merchant Settlement Frontend Design

## Goal

Expose merchant settlement account balance and settlement ledger to the merchant mini-program frontend, backed by real database data. Merchants can see their available balance at a glance and browse settlement history.

## Context

Backend already has `merchant_settlement_account` and `merchant_settlement_ledger` tables, plus `MerchantSettlementService.settleCompletedOrder()` wired into `OrderService.complete()`. No read API endpoints exist yet — settlement data is written internally but not exposed.

## Backend Additions

### New VO classes

- `SettlementAccountVo`: `availableBalance` (BigDecimal), `totalSettledAmount` (BigDecimal)
- `SettlementLedgerVo`: `orderNo` (String), `dishName` (String), `payAmount` (BigDecimal), `settlementAmount` (BigDecimal), `balanceAfter` (BigDecimal), `settledAt` (LocalDateTime)

### New Controller: `MerchantSettlementController`

```
GET /api/v1/merchant/settlement/account   →  SettlementAccountVo
GET /api/v1/merchant/settlement/ledger?page=1&size=20  →  paginated SettlementLedgerVo list
```

Both endpoints require MERCHANT role. Merchant identity resolved via `SecurityUtils.getCurrentUserId()` → `MerchantMapper` lookup, same pattern as `MerchantStatisticsController`.

### Service changes: `MerchantSettlementService`

Add `getAccount(merchantId)` and `getLedger(merchantId, page, size)` query methods. Reuse merchant identity resolution pattern from `MerchantStatisticsService`.

### Mapper changes: `MerchantSettlementLedgerMapper`

Add `selectLedgerPage(merchantId, offset, size)` method with MyBatis XML JOINing `merchant_settlement_ledger` with `meal_order` to get `order_no`, `dish_name`, `pay_amount`.

### New file: `MerchantSettlementLedgerMapper.xml`

SQL: `SELECT msl.amount AS settlementAmount, msl.balance_after AS balanceAfter, msl.settled_at AS settledAt, mo.order_no AS orderNo, mo.dish_name AS dishName, mo.pay_amount AS payAmount FROM merchant_settlement_ledger msl INNER JOIN meal_order mo ON mo.id = msl.order_id WHERE msl.merchant_id = #{merchantId} ORDER BY msl.settled_at DESC LIMIT #{offset}, #{size}`

## Frontend Additions

### Modify: `pages/merchant/index/index.vue` (merchant workbench)

Add a "可提现余额" metric card in the existing stats grid. Display `availableBalance` value. Tap navigates to settlement detail page.

### New page: `pages/merchant/settlement/index.vue`

- **Header section**: available balance (large, prominent) + total settled amount
- **Ledger list**: scrollable list with pagination (page + size params)
  - Each row: order number, dish name, pay amount, settlement amount, balance after, settlement time
  - Sorted by settlement time descending
  - Pull-to-refresh, load-more on scroll to bottom
- **Empty state**: friendly placeholder when no settlement records exist

### Modify: `pages.json`

Register `pages/merchant/settlement/index` route.

### Modify: `services/merchant.js`

Add `fetchSettlementAccount()` → `GET /api/v1/merchant/settlement/account`
Add `fetchSettlementLedger(page, size)` → `GET /api/v1/merchant/settlement/ledger`

## File Manifest

| Layer | File | Action |
|---|---|---|
| Backend VO | `merchant/vo/SettlementAccountVo.java` | Create |
| Backend VO | `merchant/vo/SettlementLedgerVo.java` | Create |
| Backend Controller | `merchant/controller/MerchantSettlementController.java` | Create |
| Backend Service | `merchant/service/MerchantSettlementService.java` | Modify |
| Backend Mapper | `merchant/mapper/MerchantSettlementLedgerMapper.java` | Modify |
| Backend XML | `resources/mapper/MerchantSettlementLedgerMapper.xml` | Create |
| Frontend Page | `pages/merchant/settlement/index.vue` | Create |
| Frontend Page | `pages/merchant/index/index.vue` | Modify |
| Frontend Route | `pages.json` | Modify |
| Frontend API | `services/merchant.js` | Modify |

## Excluded

- Admin web settlement dashboard (future phase)
- Merchant withdrawal/payout workflow
- Settlement status filtering beyond pagination
