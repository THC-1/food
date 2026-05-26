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

test('lottery page keeps its title area below the wechat capsule', () => {
  assert.match(lotteryPage, /padding-top:\s*calc\(var\(--status-bar-height\) \+ 112rpx\)/)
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

test('tab bar keeps a clear white background', () => {
  assert.equal(pagesConfig.tabBar.backgroundColor, '#FFFFFF')
})

test('lottery result reveal uses a staged transition', () => {
  assert.match(lotteryPage, /revealActive:\s*false/)
  assert.match(lotteryPage, /reveal-glow/)
  assert.match(lotteryPage, /result-reveal/)
  assert.match(lotteryPage, /finishReveal/)
  assert.match(lotteryPage, /box-reveal 1\.08s/)
  assert.match(lotteryPage, /gift-lift 0\.88s/)
})

test('lottery result reveal draws a preview card out of the box', () => {
  assert.match(lotteryPage, /reveal-card/)
  assert.match(lotteryPage, /revealCardVisible:\s*false/)
  assert.match(lotteryPage, /reveal-card-rise/)
  assert.match(lotteryPage, /reveal-card-pause/)
  assert.match(lotteryPage, /reveal-card-pause 0\.82s 0\.96s/)
  assert.match(lotteryPage, /revealDetailDelay:\s*1780/)
})
