# Lottery Page Rewrite Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rewrite the student lottery page into a clean blind-box entry experience with a lightweight rules settings panel, a separate rules detail page, and a modal draw result.

**Architecture:** Keep the existing lottery service contract and result action methods inside the current UniApp lottery page. Move mode selection and conditional controls into an in-page settings panel, move explanatory copy into a new normal page, and keep the result presentation in a page-local modal so the main screen remains focused on the blind box.

**Tech Stack:** UniApp Vue single-file components, JavaScript services already in `frontend-MiniProgram/services/student.js`, `pages.json` page configuration, Node built-in test runner for lightweight frontend contract checks.

---

## File Map

- Create `frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs`
  - Pin the approved page contract without adding a full frontend test framework.
- Modify `frontend-MiniProgram/pages/lottery/index.vue`
  - Replace the current on-page mode/result layout with the blind-box main screen, rules settings panel, and result modal while retaining existing draw/action behavior.
- Create `frontend-MiniProgram/pages/lottery-rules/index.vue`
  - Hold the explanatory lottery rules content linked from the settings panel helper.
- Modify `frontend-MiniProgram/pages.json`
  - Enable the lottery page-controlled title area and register the new rules detail page without changing the native bottom tab bar.

## Task 1: Add A Failing Frontend Contract Check

**Files:**
- Create: `frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs`
- Read: `frontend-MiniProgram/pages/lottery/index.vue`
- Read: `frontend-MiniProgram/pages.json`

- [ ] **Step 1: Write the failing test**

```js
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'

const lotteryPage = readFileSync(new URL('../pages/lottery/index.vue', import.meta.url), 'utf8')
const pagesConfig = JSON.parse(readFileSync(new URL('../pages.json', import.meta.url), 'utf8'))

test('lottery page keeps the blind-box main surface clean', () => {
  assert.match(lotteryPage, /开启美食盲盒/)
  assert.match(lotteryPage, /@tap="openRules"/)
  assert.match(lotteryPage, /rules-panel/)
  assert.match(lotteryPage, /result-modal/)
  assert.doesNotMatch(lotteryPage, /今日剩余/)
})

test('lottery rules entry keeps settings and explanation split', () => {
  assert.match(lotteryPage, /goRulesDetail/)
  assert.match(lotteryPage, /想了解抽签规则/)
  assert.match(lotteryPage, /mode === 'CONDITION'/)
})

test('page registration exposes controlled lottery title and rules detail page', () => {
  const lottery = pagesConfig.pages.find((page) => page.path === 'pages/lottery/index')
  const rules = pagesConfig.pages.find((page) => page.path === 'pages/lottery-rules/index')

  assert.equal(lottery.style.navigationStyle, 'custom')
  assert.equal(rules.style.navigationBarTitleText, '抽签规则')
  assert.equal(pagesConfig.tabBar.list.some((item) => item.pagePath === 'pages/lottery/index'), true)
})
```

- [ ] **Step 2: Run the test to verify it fails**

Run:

```powershell
node --test frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: FAIL because the current lottery page still uses visible mode cards/result cards and `pages.json` does not yet register `pages/lottery-rules/index` or custom lottery navigation.

- [ ] **Step 3: Commit the red test**

```powershell
git add -- frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
git commit -m "test: pin lottery page rewrite contract"
```

## Task 2: Rebuild The Lottery Page Shell

**Files:**
- Modify: `frontend-MiniProgram/pages/lottery/index.vue`

- [ ] **Step 1: Replace the visible template shell**

Replace the main template with a page structure shaped like:

```vue
<template>
  <view class="page lottery-page">
    <view class="lottery-titlebar">
      <view class="title-copy">
        <text class="page-title">帮我决定吃什么</text>
        <text class="page-subtitle">轻轻一抽，美味即刻揭晓～</text>
      </view>
      <button class="rules-btn" @tap="openRules">规则</button>
    </view>

    <view class="blindbox-stage">
      <view class="ambient-mark mark-one">✦</view>
      <view class="ambient-mark mark-two">☆</view>
      <view class="mascot-dot">饭</view>
      <view class="draw-box" :class="{ spinning }" @tap="draw">
        <view class="box-gift">
          <view class="gift-loop left"></view>
          <view class="gift-loop right"></view>
          <view class="gift-lid"></view>
          <view class="gift-body"></view>
          <view class="gift-ribbon"></view>
        </view>
      </view>
      <button class="open-box-btn" :class="{ disabled: spinning }" @tap="draw">
        <text>{{ spinning ? '正在开盒' : '开启美食盲盒' }}</text>
      </button>
    </view>

    <view v-if="rulesVisible" class="rules-overlay" @tap="closeRules">
      <view class="rules-panel" @tap.stop>
        <!-- mode chips, conditional controls, detail helper -->
      </view>
    </view>

    <view v-if="resultVisible && result" class="result-overlay" @tap="closeResult">
      <view class="result-modal" @tap.stop>
        <!-- existing result content and actions -->
      </view>
    </view>
  </view>
</template>
```

Keep the design ASCII where new decorative marks are not necessary for Chinese copy. If a decorative mark causes rendering risk in the target mini program, replace it with CSS shapes instead of expanding the page assets.

- [ ] **Step 2: Adjust page-local state and methods**

Add the modal and settings state while keeping existing draw/action methods:

```js
data() {
  return {
    mode: 'RANDOM',
    rulesVisible: false,
    resultVisible: false,
    spinning: false,
    result: null,
    resultFavorite: { isFavorite: false, id: null },
    couponState: { claimed: false, coupon: null },
    condition: { maxPrice: 20, minScore: 4 },
    modes: [
      { label: '随缘抽', value: 'RANDOM', desc: '全平台随机' },
      { label: '条件抽', value: 'CONDITION', desc: '按预算和评分筛选' },
      { label: '收藏抽', value: 'FAVORITE', desc: '只从收藏里抽' }
    ]
  }
}
```

Add page-local handlers:

```js
openRules() {
  this.rulesVisible = true
},
closeRules() {
  this.rulesVisible = false
},
goRulesDetail() {
  this.closeRules()
  uni.navigateTo({ url: '/pages/lottery-rules/index' })
},
closeResult() {
  this.resultVisible = false
}
```

Update the success branch of `draw()` so the clean page remains in place and the result opens in the modal:

```js
setTimeout(() => {
  this.result = result
  this.resultVisible = true
  this.loadResultFavorite()
  this.spinning = false
}, 520)
```

- [ ] **Step 3: Move settings and result presentation into their new surfaces**

Use the existing mode loop and conditional steppers inside `.rules-panel`:

```vue
<view class="mode-list">
  <view
    v-for="item in modes"
    :key="item.value"
    :class="['mode-option', mode === item.value ? 'active' : '']"
    @tap="mode = item.value"
  >
    <text class="mode-title">{{ item.label }}</text>
    <text class="mode-desc">{{ item.desc }}</text>
  </view>
</view>
<view v-if="mode === 'CONDITION'" class="condition-card">
  <!-- existing max price and min score steppers -->
</view>
<view class="rules-help">
  <text>想了解抽签规则？</text>
  <button class="rules-help-btn" @tap="goRulesDetail">?</button>
</view>
```

Use the existing result image, title, place, reason, tags, meta, and action handlers inside `.result-modal`, keeping dish-only coupon/order guards:

```vue
<button class="ghost-btn" @tap="skip">再抽一次</button>
<button class="ghost-btn" @tap="favorite">{{ resultFavorite.isFavorite ? '取消收藏' : '收藏' }}</button>
<button v-if="result.sourceType !== 'POST'" class="ghost-btn" @tap="claimCoupon">
  {{ couponState.claimed ? '券已领取' : '领优惠券' }}
</button>
<button class="primary-btn" @tap="accept">
  {{ result.sourceType === 'POST' ? '查看分享' : '就吃它' }}
</button>
<button v-if="result.sourceType !== 'POST'" class="primary-btn" @tap="goOrder">立即下单</button>
```

- [ ] **Step 4: Style the new page surfaces**

Replace the old hero/mode-first CSS with page-local styles for:

- title area with a right-side pill button
- centered blind-box stage with warm glow and small decorative accents
- floating/tap feedback for the blind box and primary action
- partial rules overlay and rounded rules panel
- mobile-safe result modal with scrollable content if needed
- clear primary/secondary action grouping in the result modal

Reuse global `.primary-btn`, `.ghost-btn`, and `.food-art` behavior only where it still reads correctly in the modal. Keep the modal readable on compact screens by bounding modal height and allowing internal vertical scroll if action rows exceed available height.

- [ ] **Step 5: Run the contract test**

Run:

```powershell
node --test frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: Still FAIL only for missing `pages.json` rules page/custom navigation expectations until Task 3 is done.

## Task 3: Add The Rules Detail Page And Register Navigation

**Files:**
- Create: `frontend-MiniProgram/pages/lottery-rules/index.vue`
- Modify: `frontend-MiniProgram/pages.json`

- [ ] **Step 1: Create the rules detail page**

Create a normal UniApp page:

```vue
<template>
  <view class="page lottery-rules-page">
    <view class="rules-hero">
      <text class="rules-kicker">美食盲盒</text>
      <text class="rules-title">抽签规则</text>
      <text class="rules-subtitle">设置想抽的范围，再把今天吃什么交给盲盒。</text>
    </view>

    <view class="rules-card">
      <text class="section-title">三种抽法</text>
      <view class="rule-item">
        <text class="rule-name">随缘抽</text>
        <text class="rule-copy">默认从当前可抽的内容里随机揭晓一份结果。</text>
      </view>
      <view class="rule-item">
        <text class="rule-name">条件抽</text>
        <text class="rule-copy">按你在设置面板里的预算上限和最低评分筛选后再抽。</text>
      </view>
      <view class="rule-item">
        <text class="rule-name">收藏抽</text>
        <text class="rule-copy">只从你的收藏范围里抽，适合在备选里快速拍板。</text>
      </view>
    </view>

    <view class="rules-card">
      <text class="section-title">抽到之后</text>
      <text class="rule-copy">你可以再抽一次、收藏结果、领取可用优惠券，或直接查看和下单。</text>
    </view>
  </view>
</template>
```

Add page-local styles that follow the current warm mini program palette and keep the content readable as a normal scrollable rules page.

- [ ] **Step 2: Register the new page and controlled lottery title area**

Update the lottery entry in `pages.json`:

```json
{
  "path": "pages/lottery/index",
  "style": {
    "navigationBarTitleText": "今天吃什么",
    "navigationStyle": "custom"
  }
}
```

Add the rules page after the lottery page:

```json
{
  "path": "pages/lottery-rules/index",
  "style": {
    "navigationBarTitleText": "抽签规则"
  }
}
```

Do not change `tabBar.list`.

- [ ] **Step 3: Run the contract test to verify it passes**

Run:

```powershell
node --test frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: PASS with three passing contract checks.

## Task 4: Verify The Frontend Rewrite

**Files:**
- Verify: `frontend-MiniProgram/pages/lottery/index.vue`
- Verify: `frontend-MiniProgram/pages/lottery-rules/index.vue`
- Verify: `frontend-MiniProgram/pages.json`

- [ ] **Step 1: Inspect the diff for scope and preserved actions**

Run:

```powershell
git diff -- frontend-MiniProgram/pages/lottery/index.vue frontend-MiniProgram/pages/lottery-rules/index.vue frontend-MiniProgram/pages.json frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: Diff is limited to the planned lottery UI surfaces and test, while the bottom tab bar entries remain unchanged.

- [ ] **Step 2: Run the contract test again after review**

Run:

```powershell
node --test frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: PASS with no failures.

- [ ] **Step 3: Run the available project verification**

If the workspace exposes a local UniApp/HBuilder build command before execution, run it and record the result. If no CLI build entry exists in the repo, explicitly record that limitation and rely on:

```powershell
node --test frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

plus manual mini program preview verification for:

1. default random draw
2. conditional draw values
3. favorite draw reachability
4. settings panel helper navigation
5. dish result modal actions
6. post result modal actions
7. unchanged native tab bar

- [ ] **Step 4: Commit the implementation**

```powershell
git add -- frontend-MiniProgram/pages/lottery/index.vue frontend-MiniProgram/pages/lottery-rules/index.vue frontend-MiniProgram/pages.json frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
git commit -m "feat: rewrite lottery blind box page"
```

## Self-Review

- The plan implements each approved surface from the design spec: clean blind-box main screen, rules settings panel, helper-linked rules detail page, result modal, and unchanged native tab bar.
- The plan intentionally does not add a daily quota badge, backend lottery changes, or unrelated page refactors.
- The same mode names and existing action handlers are used consistently across the test, lottery page steps, and rules copy.
