import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'

const pagesConfig = JSON.parse(readFileSync(new URL('../pages.json', import.meta.url), 'utf8'))
const services = readFileSync(new URL('../services/student.js', import.meta.url), 'utf8')
const drawPage = readFileSync(new URL('../pages/coupon-draw/index.vue', import.meta.url), 'utf8')
const exchangePage = readFileSync(new URL('../pages/coupon-exchange/index.vue', import.meta.url), 'utf8')
const lotteryPage = readFileSync(new URL('../pages/lottery/index.vue', import.meta.url), 'utf8')

test('coupon draw routes and service calls are registered', () => {
  assert.equal(pagesConfig.pages.some((page) => page.path === 'pages/coupon-draw/index'), true)
  assert.match(services, /\/api\/v1\/coupon-draw\/home/)
  assert.match(services, /\/api\/v1\/coupon-draw\/draw/)
})

test('coupon draw page covers daily draw and point compensation states', () => {
  assert.match(drawPage, /canDrawToday/)
  assert.match(drawPage, /POINT_COMPENSATION/)
  assert.match(drawPage, /goExchange/)
  assert.match(drawPage, /exchangePreview/)
})

test('coupon exchange route and service calls are registered', () => {
  assert.equal(pagesConfig.pages.some((page) => page.path === 'pages/coupon-exchange/index'), true)
  assert.match(services, /\/api\/v1\/coupon-exchange\/items/)
  assert.match(services, /redeemCouponExchangeItem/)
})

test('coupon exchange page loads items and redeems a selected coupon', () => {
  assert.match(exchangePage, /fetchCouponExchangeItems/)
  assert.match(exchangePage, /redeemCouponExchangeItem/)
  assert.match(exchangePage, /pointBalance/)
  assert.match(exchangePage, /redeem\(item\)/)
})

test('lottery page exposes a floating coupon draw entry', () => {
  assert.match(lotteryPage, /coupon-float-entry/)
  assert.match(lotteryPage, /\/pages\/coupon-draw\/index/)
})

test('floating coupon entry keeps a gentle motion cue', () => {
  assert.match(lotteryPage, /coupon-entry-drift/)
  assert.match(lotteryPage, /coupon-entry-glow/)
})
