# Coupon Draw Activity Design

## Goal

Add an independent student-facing coupon draw flow that is entered from the food lottery page without coupling the new feature to the existing dish lottery record flow.

The first version should let a logged-in user:

1. Enter a coupon draw page from a floating entry on the food lottery page.
2. Draw once per calendar day.
3. Win one of several configurable coupon types or receive coupon points when the draw misses.
4. See a lightweight coupon-point and exchange preview below the primary draw experience.
5. Open a separate exchange page to redeem coupon points for chosen coupons.

## Approved Scope

### In Scope

- A floating entry on the existing mini-program food lottery page.
- A new coupon draw page with the draw action as the first-screen focus.
- A new coupon point exchange detail page.
- Backend enforcement for one draw per user per day.
- Database-configured coupon templates, draw pool items, probabilities or weights, inventory, and exchange items.
- Coupon-point balance and ledger support for missed-draw compensation and point-based coupon redemption.
- Reuse of issued user coupons in the existing order preview and order creation flow.
- Schema changes delivered as a new segmented SQL file.

### Out of Scope

- Admin UI for coupon templates, draw pools, or exchange goods in the first version.
- Turning coupon points into a full visible site-wide points center in the first version.
- Extra point-earning scenarios such as reviews, check-ins, or orders in the first version.
- A detailed point ledger page in the first version.
- Generalizing the existing food lottery module into a universal reward engine.

## Current Code Context

The current backend already has a dish-lottery coupon claim path:

- `CouponController` exposes a claim endpoint under `/api/v1/coupons/lottery-records/{recordId}/claim`.
- `CouponService.claimLotteryCoupon` requires an owned dish `lottery_record`.
- The issued coupon is stored in `user_coupon`, currently scoped to the drawn dish for that dish-lottery claim path.
- Order preview and order creation already consume `user_coupon`.

That path is not the right primary path for this feature because the new coupon draw is independent from a dish draw and must support configured prize pools, misses, point compensation, and point exchange.

## Product Direction

### User Experience

The coupon draw page should feel like a focused daily reward moment, not a coupon-management dashboard.

- The first screen centers the daily draw state and draw action.
- A winning result confirms that the coupon was placed into the user's coupons.
- A miss confirms the awarded coupon points and explains the next exchange step.
- The lower part of the page shows only a compact point balance and a small exchange preview.
- The full exchange catalog belongs on a separate page.

### Future Direction

Coupon points are first used only for coupon redemption. The backend data model should still preserve point source and ledger information so later point grants from reviews, orders, or check-ins can be added without replacing the first-version storage model.

## Recommended Architecture

Use a dedicated coupon activity module and reuse `user_coupon` only as the issued-coupon result layer.

### Why

- The existing food lottery module is centered on dish and post candidates, selected food results, result actions, and order follow-through.
- The new feature has separate daily limits, reward pools, miss compensation, inventory, and exchange semantics.
- Reusing `user_coupon` after issuance keeps the existing order-side coupon usage path intact.
- Keeping templates, draw pools, and exchange inventory separate leaves a clean path for a later admin configuration UI.

## Frontend Design

### Food Lottery Floating Entry

Add a compact floating coupon entry on the existing mini-program lottery page.

- It should be visually distinct from the primary food draw button.
- It should not displace the blind-box food draw layout.
- It should navigate to the coupon draw page.
- If the user is not logged in, it should follow the existing mini-program login guidance pattern before protected actions proceed.

### Coupon Draw Page

The page should have these states:

1. **Available today**
   - Show the daily draw action prominently.
   - Show a short explanation that the user receives either a coupon or coupon-point compensation.
2. **Drawing**
   - Lock duplicate taps while the request is in flight.
   - Use a reveal state before presenting the result.
3. **Won coupon**
   - Show coupon name, coupon benefit, threshold, scope summary, and expiry hint.
   - Confirm that the coupon is available for later order use.
4. **Missed draw**
   - Show the awarded coupon points.
   - Show the updated balance or distance to an exchange target when the API provides it.
5. **Already drew today**
   - Disable the draw action.
   - Show the stored daily result summary returned by the backend so refreshes do not feel like lost results.

Below the main draw area, show:

- Current coupon-point balance.
- A small preview of exchangeable coupons.
- A clear navigation entry to the exchange detail page.

### Coupon Point Exchange Page

The exchange page should show:

- Current coupon-point balance.
- Exchange items with coupon rule summary, point cost, and availability state.
- A redemption action with confirmation and success feedback.
- Empty and failure states for unavailable catalog items or failed exchange attempts.

Detailed point ledger UI is intentionally excluded from the first version.

## Backend Design

### Boundary

Keep two layers:

1. **Issued coupon layer**
   - Continue using `user_coupon` for coupons that can be consumed by existing order flows.
2. **Coupon activity layer**
   - Add dedicated storage and services for draw configuration, draw records, coupon points, and exchange configuration.

### Suggested Tables

The exact names can follow local naming conventions during implementation, but the first version should model these concepts explicitly:

1. `coupon_template`
   - Coupon rule template.
   - Stores name, discount type, threshold, discount value, scope rule, validity rule, status, and timestamps.
2. `coupon_draw_pool`
   - Active coupon draw pool or activity definition.
   - Stores status and draw-policy metadata needed to select the first-version pool.
3. `coupon_draw_pool_item`
   - Drawable item in a pool.
   - Supports coupon-template prizes and a miss item.
   - Stores weight, inventory, status, and display order.
4. `coupon_draw_record`
   - One user draw result.
   - Stores user, pool, selected item, draw date, result type, issued coupon if won, point compensation if missed, and timestamps.
   - Must support a unique daily guard for one draw per user per calendar day.
5. `point_account`
   - Current point balance for a user.
   - First-version UI calls these coupon points, but storage should not assume every future point source is a draw miss.
6. `point_ledger`
   - Immutable point balance changes.
   - Stores user, delta, balance snapshot if adopted locally, source type, source id, description or remark, and timestamps.
7. `coupon_exchange_item`
   - Exchange shelf item.
   - Stores coupon template, point cost, exchange inventory, status, sort order, and timestamps.

If a dedicated exchange record is needed for traceability beyond the issued coupon and point ledger, implementation may add it. The design must still preserve a stable relation among redeemed exchange item, deducted points, and issued `user_coupon`.

### Existing Table Changes

`user_coupon` already contains a reserved `template_id`. The new flow should use template-backed issuance and preserve source information so dish-lottery coupons, coupon-draw rewards, and point-exchange rewards remain distinguishable.

Any required schema extension must be done in a new segmented SQL migration file. The current database baseline for analysis is:

- `database/当前完整数据库结构.sql`

The full baseline file should not be edited for this feature.

### Core Services

#### Draw Homepage Query

Return enough state for the coupon draw page to render without guessing:

- Today's draw availability.
- Today's draw result summary if a draw already exists.
- Current coupon-point balance.
- A compact exchange preview list.

#### Daily Draw Command

The command should:

1. Resolve the current user.
2. Enforce one draw per calendar day on the backend.
3. Load an active configured pool and eligible draw items.
4. Select a result according to configured weights.
5. For a coupon prize:
   - Check and deduct inventory safely.
   - Issue a `user_coupon` from the selected template.
   - Persist the draw record.
6. For a miss:
   - Persist the draw record.
   - Add the configured coupon-point compensation.
   - Write the point ledger entry.
7. Return a typed result for win or miss.

This should run transactionally. Duplicate taps or concurrent requests must not issue duplicate daily rewards.

#### Exchange Catalog Query

Return exchangeable items and current point balance for the exchange page.

#### Exchange Command

The command should:

1. Resolve the current user.
2. Validate exchange item status, inventory, and point cost.
3. Validate the user has enough points.
4. Deduct points and write the point ledger entry.
5. Deduct exchange inventory safely.
6. Issue a `user_coupon` from the selected template.
7. Return issued coupon data and the updated point balance.

This should run transactionally. Concurrent requests must not create coupons from the same insufficient balance or exhausted inventory.

## API Shape

Final routes can follow local controller conventions, but the first version needs equivalents of:

- Coupon draw homepage state query.
- Daily coupon draw command.
- Coupon point exchange catalog query.
- Coupon point exchange command.

The API should distinguish draw result kinds instead of forcing the frontend to infer them from nullable coupon fields.

Suggested result kinds:

- `COUPON`
- `POINT_COMPENSATION`

The homepage response should also expose whether the current user can draw today.

## Data Configuration

First-version configuration is SQL-driven.

Seed or migration data should provide:

- Multiple coupon templates with distinct benefits.
- One active daily coupon draw pool.
- Weighted pool items for coupon wins and at least one miss-compensation path.
- Exchange items with point costs for self-selected coupon redemption.

Later admin UI can manage the same template, draw pool, pool item, and exchange item concepts.

## Error Handling

### User-Facing Failures

- Already drew today:
  - Return a stable state or business error that lets the page refresh today's result.
- No active draw pool:
  - Show a clear temporary-unavailable message.
- Prize or exchange inventory exhausted:
  - Show unavailable state and refresh relevant preview or catalog data.
- Insufficient points:
  - Keep exchange page state usable and explain the missing balance.
- Invalid or disabled coupon template:
  - Do not issue a coupon from it.

### Consistency Rules

- Backend is authoritative for daily limits.
- Issuance, inventory deduction, draw record creation, point changes, and exchange operations should stay transactionally consistent.
- Point balance changes should be traceable through ledger entries.
- Frontend should not locally fabricate point balances or daily eligibility.

## Testing Strategy

### Backend

Cover:

1. A user can draw once on a day.
2. A repeated draw for the same day is rejected or resolves to the stored state without issuing a second reward.
3. A coupon win creates a draw record and an issued `user_coupon`.
4. A miss creates a draw record, increases point balance, and writes the point ledger.
5. Configured weights only consider eligible active draw items.
6. Inventory exhaustion does not over-issue under concurrent draw attempts.
7. Exchange rejects insufficient points.
8. Exchange success deducts points, writes the ledger, deducts inventory, and issues a coupon.
9. Existing order coupon usage remains compatible with newly issued template-backed coupons.

### Frontend

Cover:

1. Floating entry exists on the food lottery page and navigates to the coupon draw page.
2. Coupon draw page renders available, drawing, win, miss, and already-drew states.
3. Lightweight point preview and exchange entry appear below the main draw area.
4. Exchange page renders catalog, availability states, insufficient-points feedback, and redemption success.
5. Protected flows preserve the existing login guidance behavior.

## Branching Note

Implementation should begin on a new branch so this feature does not disturb ongoing lottery-page work.

The current working tree already has substantial uncommitted changes on `codex/lottery-page-rewrite`, including coupon and order work that this design reads as current context. Branch isolation must be handled carefully before business-code changes begin so those changes are not accidentally reverted or mixed without intent.
