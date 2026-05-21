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
