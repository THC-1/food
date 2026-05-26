# Mine Page Redesign Design

## Goal

Redesign the mini program "我的" page from a single overloaded screen with inline tabs and inline edit forms into a lightweight personal center with card-based navigation to dedicated secondary pages.

Hard constraints:

- Do not modify backend APIs.
- Do not add new user-facing features.
- Preserve all existing "我的" page capabilities by moving them to clearer homes.
- Keep the existing merchant workbench entry behavior unchanged.

The new layout should follow the reference design direction:

- Profile header with avatar, nickname, ID, and a small edit entry.
- Quick stats row showing at-a-glance counts for existing data: coupons, favorites, eat-list.
- Order management card with status-driven entry points based only on existing order fields.
- Functional menu list for lower-frequency existing features.
- Remove the 5-tab inline list system from the main page.
- Remove inline editing from the main page; editing navigates to dedicated pages.

## Current Context

The existing page at `frontend-MiniProgram/pages/mine/index.vue` currently handles:

- Profile display and inline editing: nickname, phone, avatar upload.
- Preference display and inline editing: budget range, taste, avoid-tags.
- Merchant workbench entry, always visible, navigating to `/pages/merchant/index/index`.
- 5 inline tabs: 收藏, 想吃, 抽签, 订单, 分享.
- Login/logout flow.

Problems with the current approach:

1. 5 inline tabs cram too much into one screen.
2. Inline edit forms push content down and lose user context.
3. `loadLists()` fires 5 concurrent list API calls on page enter, most unused by the user.
4. 收藏 and 想吃 are closely related and can live in one secondary page.
5. 分享 duplicates the top-level sharing area conceptually, but "我的分享" is still an existing personal function and must not be removed.
6. Order list is buried inside the tab strip.

## Approved Product Decisions

### Main Page (`mine/index.vue`)

The page becomes a navigation hub with no inline lists or inline edit forms.

**Profile header:**

- Avatar, nickname, user ID.
- Avatar and edit entry navigate to the profile edit page when logged in.
- Login button for logged-out state.
- Edit/logout actions for logged-in state.
- No inline profile form.

**Quick stats row:**

- Three numbers in a single card: 收藏, 想吃, 优惠券.
- 收藏 navigates to `pages/mine-favorites/index` with the 收藏 tab selected.
- 想吃 navigates to `pages/mine-favorites/index?tab=eatList`.
- 优惠券 navigates to an existing coupon-related page. Do not create a new coupon page for this redesign.
- Counts are derived from existing frontend services only:
  - `fetchFavorites({ size: 1 })` for `total`.
  - `fetchEatList({ size: 1 })` for `total`.
  - `fetchCoupons('UNUSED')` and `Array.length` because the existing coupon API returns a list, not a paged object.

**Order management card:**

- Section title "我的订单" with a "全部订单" link on the right.
- Status entries must map to existing backend fields only:
  - 全部: no filter.
  - 待支付: `payStatus === 'UNPAID'` or `orderStatus === 'WAITING_PAY'`.
  - 待使用: `orderStatus === 'PREPARING'`.
  - 已完成: `orderStatus === 'COMPLETED'`.
  - 已取消: `orderStatus === 'CANCELLED'`.
- Do not introduce "待评价" or `REVIEWING`; those states do not currently exist.
- Each icon navigates to the orders page with a client-side filter query.
- Red badge on "待使用" shows the derived count of `PREPARING` orders.
- Counts are derived from the existing `fetchOrders({ size: 50 })` response. This is a lightweight approximation from the first page, not a new accurate backend count API.

**Functional menu list:**

- Clean list with icons, labels, and chevron arrows.
- Menu items preserve existing functions:
  - 我的收藏 → `/pages/mine-favorites/index`
  - 抽签记录 → `/pages/mine-history/index`
  - 我的分享 → `/pages/mine-posts/index`
  - 偏好设置 → `/pages/mine-preferences/index`

**Merchant entry:**

- Keep the current merchant workbench entry behavior unchanged.
- Do not add merchant identity detection to the mine page.
- Do not change routing logic to conditionally route merchants and non-merchants.
- The existing `goMerchant()` behavior continues to navigate to `/pages/merchant/index/index`; the merchant pages continue handling login, application, and audit status themselves.

**Login empty state:**

- When not logged in, show the profile header with a login button and a prompt.
- Hide stats, orders, and personal menu items below the header.
- Keep the merchant workbench entry visibility consistent with the current page unless a separate product decision changes it.

### Secondary Pages

**Favorites page (`pages/mine-favorites/index.vue`):**

- Combines current 收藏 and 想吃 into one page with two tabs: 收藏 / 想吃.
- Each tab loads its own list on demand.
- Reuses existing favorite rendering and actions:
  - `fetchFavorites`
  - `deleteFavorite`
  - existing `favoriteTitle`, `favoriteSub`, `goFavoriteDetail`
- Reuses existing eat-list rendering and actions:
  - `fetchEatList`
  - `markEatListEaten`
  - `deleteEatList`
- 收藏 can contain dish or post targets, so detail navigation must preserve the existing target-type branching.

**Lottery history page (`pages/mine-history/index.vue`):**

- Moves the current 抽签 tab list into a dedicated page.
- Reuses `fetchLotteryRecords`, `actionText`, and `goLotteryDetail`.
- Loads on demand in `onShow`.

**Orders page (`pages/mine-orders/index.vue`):**

- Displays the user's existing order list.
- Accepts a `status` query parameter for client-side preselection:
  - `all`
  - `waitingPay`
  - `preparing`
  - `completed`
  - `cancelled`
- Calls the existing `fetchOrders({ page, size })`; the backend does not currently accept a status parameter.
- Filters the loaded records on the frontend.
- Reuses existing order card rendering and `orderStatusText` logic.

**My posts page (`pages/mine-posts/index.vue`):**

- Moves the current 分享 tab list into a dedicated page.
- Reuses `fetchMyPosts`, `deletePost`, `goPostDetail`, and existing delete confirmation behavior.
- Do not rely on `/pages/posts/index?mine=true`; the existing posts page does not currently implement that query behavior.

**Profile edit page (`pages/mine-edit/index.vue`):**

- Contains nickname and phone edit form.
- Avatar upload via tap on the avatar image.
- Save and cancel buttons.
- Reuses existing `saveProfile` and `chooseAvatar` logic.

**Preferences edit page (`pages/mine-preferences/index.vue`):**

- Contains preference edit form: min price, max price, taste preference, avoid tags.
- Save and cancel buttons.
- Reuses existing `savePreferences` logic and validation.

### Navigation Changes

- Remove the 5 inline tabs from `mine/index.vue`.
- All personal secondary pages are navigated to via `uni.navigateTo`.
- The bottom native tab bar remains unchanged.
- Merchant workbench entry remains unchanged.

## Visual Direction

- Follow the reference hierarchy: header → stats → orders → menu list.
- Use the existing warm palette (`#FFF7EA`, `#2b2118`, `#e94b35`, `#fffdf7`).
- Cards use rounded corners with subtle borders.
- Stats row: three numbers separated by thin dividers, centered in a white card.
- Order icons: circular backgrounds with primary-colored icons; badge uses error red.
- Menu list: full-width white card with icon + label + chevron rows separated by thin dividers.
- Keep generous spacing between sections.
- Merchant entry visual treatment should remain consistent with the current page unless separately redesigned.

## Technical Shape

### Main Page State

The main page data reduces to the state needed for the shell:

```js
data() {
  return {
    profile: {},
    loggedIn: false,
    isLoggingIn: false,
    stats: { coupons: 0, favorites: 0, eatList: 0 },
    orderCounts: { waitingPay: 0, preparing: 0, completed: 0, cancelled: 0 }
  }
}
```

On page enter (`onShow`), load:

1. Profile, if logged in.
2. Stats derived from existing list APIs.
3. Order counts derived from existing order list data.

Do not load preferences, favorites records, eat-list records, lottery history, order list UI records, or my posts records on the main page unless they are needed for counts.

### Existing API Constraints

- `fetchCoupons(status)` returns an array, not a paged result.
- `fetchOrders(params)` supports `page` and `size`; it does not support server-side status filtering.
- Existing order status values are `WAITING_PAY`, `PREPARING`, `COMPLETED`, `CANCELLED`; payment status uses `UNPAID` and `PAID`.
- Merchant services use a separate merchant login flow. The mine page should not call merchant login or merchant profile APIs as part of this redesign.

## Error And Empty Handling

- Login failures continue to show a modal with the error message.
- Profile/stats loading failures show a toast and leave the page in a degraded but usable state.
- Secondary pages handle their own loading and empty states independently.
- Each secondary page shows an empty state message when its list is empty, reusing existing copy where possible.

## Verification Plan

Verify the redesign with the following flows:

1. Open "我的" page logged out → see login button and empty state prompt.
2. Log in → see profile header, stats numbers, order card, personal menu list, and unchanged merchant entry.
3. Tap avatar/edit → navigate to profile edit page → change nickname → save → return → see updated nickname.
4. Tap 收藏 stat/menu → navigate to favorites page → see 收藏 tab selected.
5. Tap 想吃 stat → navigate to favorites page → see 想吃 tab selected.
6. Tap 待使用 order icon → navigate to orders page with `preparing` filter selected.
7. Tap 全部订单 → navigate to orders page with all orders selected.
8. Tap 抽签记录 → navigate to lottery history page.
9. Tap 我的分享 → navigate to my posts page; delete behavior still works.
10. Tap 偏好设置 → navigate to preferences page → edit taste → save → return.
11. Tap 卖家工作台 → existing merchant workbench flow is unchanged.
12. Verify the native bottom tab bar is unchanged.
13. Verify no inline edit forms or 5-tab list system appear on the main "我的" page.

## Out Of Scope

- Changing the bottom native tab bar configuration.
- Modifying backend APIs.
- Adding new order statuses or review workflow.
- Adding a new coupon center page.
- Modifying order creation or payment flow.
- Modifying merchant dashboard, merchant application flow, or merchant login behavior.
- Rebuilding the public sharing/posts page.
