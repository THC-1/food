import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'

const pagesConfig = JSON.parse(readFileSync(new URL('../pages.json', import.meta.url), 'utf8'))
const minePage = readFileSync(new URL('../pages/mine/index.vue', import.meta.url), 'utf8')

const expectedTabBarList = [
  {
    pagePath: 'pages/index/index',
    text: '首页',
    iconPath: 'static/tabbar/home.png',
    selectedIconPath: 'static/tabbar/home-active.png'
  },
  {
    pagePath: 'pages/rankings/index',
    text: '排行',
    iconPath: 'static/tabbar/canteen.png',
    selectedIconPath: 'static/tabbar/canteen-active.png'
  },
  {
    pagePath: 'pages/lottery/index',
    text: '抽签',
    iconPath: 'static/tabbar/lottery.png',
    selectedIconPath: 'static/tabbar/lottery-active.png'
  },
  {
    pagePath: 'pages/posts/index',
    text: '分享',
    iconPath: 'static/tabbar/share.png',
    selectedIconPath: 'static/tabbar/share-active.png'
  },
  {
    pagePath: 'pages/mine/index',
    text: '我的',
    iconPath: 'static/tabbar/mine.png',
    selectedIconPath: 'static/tabbar/mine-active.png'
  }
]

test('mine shell replaces inline tabs and inline edit state', () => {
  for (const landmark of ['profile-card', 'stats-card', 'order-card', 'menu-list']) {
    assert.match(minePage, new RegExp(landmark))
  }

  for (const removedInlineState of [
    "activeTab === 'favorite'",
    "activeTab === 'eatList'",
    "activeTab === 'orders'",
    'editingProfile',
    'editingPreferences',
    'profileForm',
    'preferenceForm'
  ]) {
    assert.equal(minePage.includes(removedInlineState), false)
  }
})

test('mine secondary pages are registered without changing native tab bar', () => {
  const registeredPages = pagesConfig.pages.map((page) => page.path)
  for (const pagePath of [
    'pages/mine-favorites/index',
    'pages/mine-history/index',
    'pages/mine-orders/index',
    'pages/mine-posts/index',
    'pages/mine-edit/index',
    'pages/mine-preferences/index'
  ]) {
    assert.equal(registeredPages.includes(pagePath), true)
  }

  assert.deepEqual(pagesConfig.tabBar.list, expectedTabBarList)
})

test('mine shell navigates to personal pages and keeps merchant entry unchanged', () => {
  for (const route of [
    '/pages/mine-favorites/index',
    '/pages/mine-history/index',
    '/pages/mine-orders/index',
    '/pages/mine-posts/index',
    '/pages/mine-edit/index',
    '/pages/mine-preferences/index'
  ]) {
    assert.match(minePage, new RegExp(route.replaceAll('/', '\\/')))
  }

  assert.match(minePage, /\/pages\/merchant\/index\/index/)
  assert.doesNotMatch(minePage, /services\/merchant/)
  assert.doesNotMatch(minePage, /fetchMerchant|merchantProfile|isMerchant/)
})

test('mine shell only uses existing frontend APIs for counts', () => {
  assert.match(minePage, /fetchFavorites\(\{\s*size:\s*1\s*\}\)/)
  assert.match(minePage, /fetchEatList\(\{\s*size:\s*1\s*\}\)/)
  assert.match(minePage, /fetchCoupons\('UNUSED'\)/)
  assert.match(minePage, /fetchOrders\(\{\s*size:\s*50\s*\}\)/)
  assert.doesNotMatch(minePage, /fetchCoupons\(\{\s*size:/)
  assert.doesNotMatch(minePage, /fetchOrders\(\{[^}]*status/)
})
