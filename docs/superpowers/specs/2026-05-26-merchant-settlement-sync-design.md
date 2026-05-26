# Merchant Settlement Sync Design

## Goal

When a student marks a paid preparing order as completed, the merchant should receive the order pay amount immediately in an auditable settlement account. The operation must be transactional and idempotent so repeated completion attempts cannot credit the merchant twice.

## Current State

- `OrderService.complete(Long id)` owns the student order completion flow.
- `meal_order` already stores `merchant_id`, `pay_amount`, `order_status`, `pay_status`, and `completed_at`.
- Completing an order currently only changes `order_status` from `PREPARING` to `COMPLETED`.
- There is no merchant balance table, no merchant settlement ledger, and no settlement side effect.

## Recommended Approach

Add a merchant settlement account table and a merchant settlement ledger table. `OrderService.complete` will call a new settlement service only after the order status update succeeds.

This keeps money movement separate from merchant profile data, gives us a durable audit trail, and supports future withdrawal or payout workflows without redesigning the order table.

## Data Model

### `merchant_settlement_account`

One row per merchant.

- `id`: primary key.
- `merchant_id`: unique merchant id.
- `available_balance`: current balance available to the merchant.
- `total_settled_amount`: lifetime completed-order amount credited to this account.
- `created_at`, `updated_at`: timestamps.

### `merchant_settlement_ledger`

One row per credited order.

- `id`: primary key.
- `merchant_id`: merchant receiving the credit.
- `order_id`: source order id, unique to prevent duplicate settlement.
- `settlement_type`: initially `ORDER_COMPLETED`.
- `amount`: credited amount, using `meal_order.pay_amount`.
- `balance_after`: account balance after this ledger entry.
- `settled_at`: settlement timestamp.
- `created_at`: insertion timestamp.

The unique index on `order_id` is the final guard against repeated credits.

## Application Flow

1. Student calls `POST /api/v1/orders/{id}/complete`.
2. `OrderService.complete` loads the student-owned order.
3. If the order is already `COMPLETED`, return the order detail without settlement.
4. If the order is not `PREPARING` and `PAID`, reject it.
5. Update the order to `COMPLETED` with `completed_at`.
6. If the update affected one row, call `MerchantSettlementService.settleCompletedOrder(order)`.
7. The settlement service creates the merchant account if it does not exist, increments `available_balance` and `total_settled_amount`, then inserts a ledger row.
8. Return the completed order detail.

The order update and settlement happen in the same Spring transaction.

## Idempotency And Concurrency

- The order update is guarded by `order_status = PREPARING` and `pay_status = PAID`.
- Settlement only runs after a successful guarded update.
- `merchant_settlement_ledger.order_id` is unique, preventing duplicate credits even if settlement is called twice.
- Already-completed orders return normally and do not settle again.

## Error Handling

- Missing order: `404 order not found`.
- Invalid state: `400 only preparing orders can be completed`.
- Duplicate settlement: treated as already settled; no second balance increment should occur.
- Database failures roll back the order completion and settlement together.

## Testing

Add focused service tests before production code:

- Completing a paid preparing order invokes settlement with the order amount and merchant id.
- Completing a non-preparing order does not invoke settlement.
- Completing an already completed order returns the detail without invoking settlement.
- Settlement creates an account, increments balances, and writes a ledger entry.
- Settlement is idempotent for an already settled order.

## Scope

Included:

- Backend database migration SQL.
- Backend entities, mappers, and service for settlement.
- Wiring into `OrderService.complete`.
- Unit tests around order completion and settlement behavior.

Excluded:

- Merchant withdrawal or payout workflow.
- Admin finance dashboard.
- Frontend balance display, unless later requested.
