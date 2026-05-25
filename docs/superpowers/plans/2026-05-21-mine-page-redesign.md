# Mine Page Redesign Implementation Plan

**Goal:** Redesign the mini program "我的" page into a lightweight personal center while preserving existing functionality and avoiding backend changes.

**Architecture:** Strip `pages/mine/index.vue` down to profile, stats, orders, and personal navigation. Move existing inline sections into secondary pages that load data on demand. Keep the merchant workbench entry behavior unchanged.

**Hard constraints:**

- Do not modify backend code or backend API contracts.
- Do not add new business features.
- Do not change `tabBar.list`.
- Do not change the merchant workbench entry route or merchant login/application flow.
- Preserve current actions: favorites removal, eat-list management, lottery history navigation, order viewing, post deletion, profile edit, preference edit, login/logout.

---

## File Map

- Create `frontend-MiniProgram/tests/mine-page-redesign.test.mjs`
  - Pin the page contract and prevent accidental removal of existing mine functions.
- Modify `frontend-MiniProgram/pages/mine/index.vue`
  - Replace the 5-tab + inline-edit layout with the new shell.
- Create `frontend-MiniProgram/pages/mine-favorites/index.vue`
  - Combined 收藏 / 想吃 page.
- Create `frontend-MiniProgram/pages/mine-history/index.vue`
  - 抽签记录 page.
- Create `frontend-MiniProgram/pages/mine-orders/index.vue`
  - Order list page with frontend status filters.
- Create `frontend-MiniProgram/pages/mine-posts/index.vue`
  - 我的分享 page.
- Create `frontend-MiniProgram/pages/mine-edit/index.vue`
  - Profile edit page.
- Create `frontend-MiniProgram/pages/mine-preferences/index.vue`
  - Preferences edit page.
- Modify `frontend-MiniProgram/pages.json`
  - Register the six new pages.

---

## Task 1: Add A Failing Frontend Contract Check

**Files:**

- Create: `frontend-MiniProgram/tests/mine-page-redesign.test.mjs`
- Read: `frontend-MiniProgram/pages/mine/index.vue`
- Read: `frontend-MiniProgram/pages.json`

- [ ] **Step 1: Write the failing test**

The test should check:

- `mine/index.vue` includes the new shell landmarks:
  - `profile-card`
  - `stats-card`
  - `order-card`
  - `menu-list`
- `mine/index.vue` no longer includes the old inline system:
  - `activeTab === 'favorite'`
  - `activeTab === 'eatList'`
  - `activeTab === 'orders'`
  - `editingProfile`
  - `editingPreferences`
- New secondary pages are registered in `pages.json`:
  - `pages/mine-favorites/index`
  - `pages/mine-history/index`
  - `pages/mine-orders/index`
  - `pages/mine-posts/index`
  - `pages/mine-edit/index`
  - `pages/mine-preferences/index`
- `tabBar.list` remains unchanged.
- `mine/index.vue` navigates to the new personal secondary pages.
- `mine/index.vue` still navigates merchant entry to `/pages/merchant/index/index`.
- `mine/index.vue` does not import or call merchant services.

- [ ] **Step 2: Run the test to verify it fails**

```powershell
node --test frontend-MiniProgram/tests/mine-page-redesign.test.mjs
```

Expected: FAIL because the current mine page still has inline tabs/edit forms and the new secondary pages are not registered.

---

## Task 2: Rebuild The Mine Page Shell

**Files:**

- Modify: `frontend-MiniProgram/pages/mine/index.vue`

- [ ] **Step 1: Replace the template**

Remove from the main page:

- The preference display card.
- Inline profile edit form.
- Inline preference edit form.
- The 5-tab strip.
- Inline 收藏 / 想吃 / 抽签 / 订单 / 分享 lists.

Keep or recreate on the main page:

- Profile header.
- Logged-out prompt.
- Stats card.
- Order card.
- Personal menu list.
- Existing merchant workbench entry behavior.

Use explicit no-argument handlers in the template:

```vue
<view class="stat-item" @tap="goFavorites()">
<view class="stat-item" @tap="goFavorites('eatList')">
<text class="section-link" @tap="goOrders()">全部订单 ></text>
```

Do not write `@tap="goFavorites"` when the method accepts a tab argument, because the tap event object can be passed as the first argument.

- [ ] **Step 2: Replace the main page state**

Use only lightweight shell state:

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

Do not keep main-page arrays for:

- `favorites`
- `eatList`
- `history`
- `orders`
- `myPosts`

Do not keep:

- `activeTab`
- `tabs`
- `editingProfile`
- `editingPreferences`
- `profileForm`
- `preferenceForm`
- `preferences`

- [ ] **Step 3: Load only shell data**

On `onShow`, if logged in:

- Fetch profile with `fetchProfile()`.
- Derive stats:
  - `fetchFavorites({ size: 1 })` → `total`.
  - `fetchEatList({ size: 1 })` → `total`.
  - `fetchCoupons('UNUSED')` → array length.
- Derive order counts from `fetchOrders({ size: 50 })`.

Important API details:

- `fetchCoupons` accepts a status string and returns an array. Do not call `fetchCoupons({ size: 1 })`.
- `fetchOrders` does not accept `status`; do not send status filters to the backend.
- Treat order counts as derived from the first page of existing order data.

- [ ] **Step 4: Add navigation methods**

Navigation methods:

- `goEditProfile()` → `/pages/mine-edit/index`
- `goFavorites(tab)` → `/pages/mine-favorites/index` or `/pages/mine-favorites/index?tab=eatList`
- `goOrders(status)` → `/pages/mine-orders/index` or `/pages/mine-orders/index?status=<value>`
- `goHistory()` → `/pages/mine-history/index`
- `goMyPosts()` → `/pages/mine-posts/index`
- `goPreferences()` → `/pages/mine-preferences/index`
- `goMerchant()` → keep `/pages/merchant/index/index`

Whitelist query values:

- Favorites tab: `favorite`, `eatList`.
- Orders status: `all`, `waitingPay`, `preparing`, `completed`, `cancelled`.

Do not add `isMerchant` state or merchant-profile probing to the mine page.

- [ ] **Step 5: Replace styles**

Add styles for the new shell:

- `.profile-card`
- `.stats-card`
- `.order-card`
- `.menu-list`
- `.menu-item`
- `.login-empty`

Keep merchant entry styles if the existing merchant workbench card is kept.

Remove styles that only supported inline tabs and inline forms unless reused by secondary pages.

---

## Task 3: Create Favorites And Eat-List Page

**Files:**

- Create: `frontend-MiniProgram/pages/mine-favorites/index.vue`

- [ ] **Step 1: Build two-tab page**

Tabs:

- 收藏 (`favorite`)
- 想吃 (`eatList`)

Accept `tab` query param in `onLoad`. Default to `favorite`. Whitelist values.

- [ ] **Step 2: Reuse existing 收藏 logic**

Move/reuse from current `mine/index.vue`:

- `fetchFavorites`
- `deleteFavorite`
- `favoritePost`
- `favoriteTitle`
- `favoriteSub`
- `goFavoriteDetail`
- `shortName`
- `goDetail`
- `goPostDetail`

Do not simplify favorite navigation to `goDetail(item)`, because favorites may target posts as well as dishes.

- [ ] **Step 3: Reuse existing 想吃 logic**

Move/reuse:

- `fetchEatList`
- `markEatListEaten`
- `deleteEatList`
- `markEaten`
- `removeEatList`

Load only the active tab on demand. After mutations, refresh or update only the relevant list.

---

## Task 4: Create Lottery History Page

**Files:**

- Create: `frontend-MiniProgram/pages/mine-history/index.vue`

- [ ] **Step 1: Move the 抽签 tab**

Move/reuse:

- `fetchLotteryRecords`
- `actionText`
- `goLotteryDetail`
- `goDetail`
- `goPostDetail`

Load history in `onShow`. Keep the existing empty-state copy.

---

## Task 5: Create Orders Page

**Files:**

- Create: `frontend-MiniProgram/pages/mine-orders/index.vue`

- [ ] **Step 1: Build status filter tabs**

Tabs:

- 全部 → `all`
- 待支付 → `waitingPay`
- 待使用 → `preparing`
- 已完成 → `completed`
- 已取消 → `cancelled`

Accept `status` query param in `onLoad`. Default to `all`. Whitelist values.

- [ ] **Step 2: Load and filter existing order list**

Use `fetchOrders({ page, size })`.

Filter records on the frontend:

- `waitingPay`: `order.payStatus === 'UNPAID' || order.orderStatus === 'WAITING_PAY'`
- `preparing`: `order.orderStatus === 'PREPARING'`
- `completed`: `order.orderStatus === 'COMPLETED'`
- `cancelled`: `order.orderStatus === 'CANCELLED'`

Do not use `UNPAID` as an `orderStatus`.
Do not introduce `REVIEWING` or 待评价.

- [ ] **Step 3: Reuse existing order display helpers**

Move/reuse:

- order card rendering
- `orderStatusText`
- `goDetail`

---

## Task 6: Create My Posts Page

**Files:**

- Create: `frontend-MiniProgram/pages/mine-posts/index.vue`

- [ ] **Step 1: Move the 分享 tab**

Move/reuse:

- `fetchMyPosts`
- `deletePost`
- `removePost`
- `goPostDetail`
- `shortName`

Keep the existing delete confirmation flow. Do not rely on `/pages/posts/index?mine=true`, because `pages/posts/index.vue` does not currently support that query.

---

## Task 7: Create Edit And Preferences Pages

**Files:**

- Create: `frontend-MiniProgram/pages/mine-edit/index.vue`
- Create: `frontend-MiniProgram/pages/mine-preferences/index.vue`

- [ ] **Step 1: Create profile edit page**

Move/reuse:

- `fetchProfile`
- `updateProfile`
- `uploadStudentImage`
- `chooseAvatar`
- `saveProfile`
- `syncForms` profile portion
- `avatarUrl`

On save, call `updateProfile`, show the existing success toast, then `uni.navigateBack()`.

- [ ] **Step 2: Create preferences edit page**

Move/reuse:

- `fetchPreferences`
- `updatePreferences`
- `savePreferences`
- existing min/max validation
- `syncForms` preference portion

On save, call `updatePreferences`, show the existing success toast, then `uni.navigateBack()`.

---

## Task 8: Register New Pages

**Files:**

- Modify: `frontend-MiniProgram/pages.json`

- [ ] **Step 1: Register six new pages**

Add after the existing `pages/mine/index` entry:

```json
{
  "path": "pages/mine-favorites/index",
  "style": { "navigationBarTitleText": "我的收藏" }
},
{
  "path": "pages/mine-history/index",
  "style": { "navigationBarTitleText": "抽签记录" }
},
{
  "path": "pages/mine-orders/index",
  "style": { "navigationBarTitleText": "我的订单" }
},
{
  "path": "pages/mine-posts/index",
  "style": { "navigationBarTitleText": "我的分享" }
},
{
  "path": "pages/mine-edit/index",
  "style": { "navigationBarTitleText": "编辑资料" }
},
{
  "path": "pages/mine-preferences/index",
  "style": { "navigationBarTitleText": "偏好设置" }
}
```

Do not change `tabBar.list`.

---

## Task 9: Verify

- [ ] **Step 1: Run contract test**

```powershell
node --test frontend-MiniProgram/tests/mine-page-redesign.test.mjs
```

Expected: PASS.

- [ ] **Step 2: Inspect diff scope**

Diff should be limited to:

- `frontend-MiniProgram/pages/mine/index.vue`
- new `frontend-MiniProgram/pages/mine-*` pages
- `frontend-MiniProgram/pages.json`
- `frontend-MiniProgram/tests/mine-page-redesign.test.mjs`

There should be no backend changes and no `tabBar.list` changes.

- [ ] **Step 3: Manual verification flows**

Verify:

- Logged-out mine page.
- Login and profile display.
- Profile edit and avatar upload.
- Favorites tab and eat-list tab.
- Lottery history.
- Order filters: all, waitingPay, preparing, completed, cancelled.
- My posts list and delete confirmation.
- Preferences edit.
- Existing merchant workbench entry still opens `/pages/merchant/index/index`.

---

## Self-Review

- The main page no longer owns inline list data or inline edit forms.
- Existing functionality has a secondary page home.
- Order filtering uses existing backend data and frontend filtering only.
- Coupon count matches the current `fetchCoupons` return shape.
- Merchant entry behavior is unchanged.
- No backend API or bottom tab bar changes are required.
