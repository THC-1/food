# Lottery Result Reveal Motion Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a short blind-box reveal transition before the lottery result modal settles into view.

**Architecture:** Keep all reveal behavior page-local in the lottery page. Add transient reveal state around the existing draw success path, use CSS classes and keyframes for the box anticipation, local glow, overlay fade, and modal settle, and clear reveal state on draw failure or result dismissal.

**Tech Stack:** UniApp Vue single-file component, JavaScript state methods, CSS keyframes, existing Node built-in contract test.

---

## File Map

- Modify `frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs`
  - Pin the reveal state and class hooks before implementation.
- Modify `frontend-MiniProgram/pages/lottery/index.vue`
  - Add reveal state, reveal stage markup/classes, draw-flow cleanup, and motion styles.

## Task 1: Add A Failing Reveal Contract Check

**Files:**
- Modify: `frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs`

- [ ] Add checks that the lottery page contains reveal state and motion hooks:

```js
test('lottery result reveal uses a short staged transition', () => {
  assert.match(lotteryPage, /revealActive:\s*false/)
  assert.match(lotteryPage, /reveal-glow/)
  assert.match(lotteryPage, /result-reveal/)
  assert.match(lotteryPage, /finishReveal/)
})
```

- [ ] Run:

```powershell
node --test frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: FAIL because the current page opens the modal directly after draw success.

## Task 2: Add Reveal State To The Draw Flow

**Files:**
- Modify: `frontend-MiniProgram/pages/lottery/index.vue`

- [ ] Add page state for `revealActive` and a short reveal timer handle.
- [ ] Add helper methods:

```js
startReveal(result) {
  this.result = result
  this.revealActive = true
  this.revealTimer = setTimeout(() => {
    this.finishReveal()
  }, 360)
},
finishReveal() {
  this.resultVisible = true
  this.revealActive = false
  this.loadResultFavorite()
  this.spinning = false
  this.clearRevealTimer()
},
clearRevealTimer() {
  if (!this.revealTimer) return
  clearTimeout(this.revealTimer)
  this.revealTimer = null
}
```

- [ ] Replace the direct modal success branch with `startReveal(result)`.
- [ ] On draw failure and modal close, clear transient reveal state.

## Task 3: Add Reveal Markup And Motion Styling

**Files:**
- Modify: `frontend-MiniProgram/pages/lottery/index.vue`

- [ ] Add localized reveal markup near the box stage:

```vue
<view v-if="revealActive" class="reveal-glow">
  <view class="reveal-ring"></view>
  <view class="reveal-star reveal-star-one"></view>
  <view class="reveal-star reveal-star-two"></view>
  <view class="reveal-star reveal-star-three"></view>
</view>
```

- [ ] Bind reveal classes to the box stage and result modal:

```vue
<view class="draw-box" :class="{ spinning, revealing: revealActive }" @tap="draw">
...
<view class="result-modal result-reveal" @tap.stop>
```

- [ ] Add CSS keyframes for:
  - stronger box anticipation during reveal
  - gift lift/open accent
  - warm ring bloom
  - small star fade/scale
  - result overlay fade
  - result modal settle

Keep glow localized and warm. Avoid full-screen white flashes.

## Task 4: Verify

**Files:**
- Verify: `frontend-MiniProgram/pages/lottery/index.vue`
- Verify: `frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs`

- [ ] Run:

```powershell
node --test frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: PASS.

- [ ] Run:

```powershell
git diff --check -- frontend-MiniProgram/pages/lottery/index.vue frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: no whitespace errors.

- [ ] Preview in the mini program runtime and verify:
  - successful draws reveal before the result modal settles
  - draw failures leave no glow or stuck result overlay
  - modal actions stay usable after reveal
