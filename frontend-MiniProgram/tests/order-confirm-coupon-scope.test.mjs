import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'

const orderConfirmPage = readFileSync(new URL('../pages/order-confirm/index.vue', import.meta.url), 'utf8')

test('order confirm page matches merchant scoped coupons against preview merchant id', () => {
  assert.match(orderConfirmPage, /coupon\.scopeType === 'MERCHANT'/)
  assert.match(orderConfirmPage, /coupon\.scopeMerchantId/)
  assert.match(orderConfirmPage, /this\.preview\.merchantId/)
  assert.match(orderConfirmPage, /return true\s+}\s+return this\.preview\.merchantId && String\(coupon\.scopeMerchantId\) === String\(this\.preview\.merchantId\)/)
})

test('coupon sheet waits for order preview before marking coupons unavailable by amount', () => {
  assert.match(orderConfirmPage, /hasPreviewAmount/)
  assert.match(orderConfirmPage, /_available: matchesDish && meetsAmount/)
})

test('coupon sheet puts selected and available coupons before unavailable coupons', () => {
  assert.match(orderConfirmPage, /sourceCoupons/)
  assert.match(orderConfirmPage, /couponSortRank/)
  assert.match(orderConfirmPage, /selectedCoupon/)
  assert.match(orderConfirmPage, /\.sort\(\(left, right\) => this\.couponSortRank\(left\) - this\.couponSortRank\(right\)\)/)
})

test('coupon sheet collapses unavailable coupons by default', () => {
  assert.match(orderConfirmPage, /showUnavailableCoupons: false/)
  assert.match(orderConfirmPage, /availableSheetCoupons/)
  assert.match(orderConfirmPage, /unavailableSheetCoupons/)
  assert.match(orderConfirmPage, /toggleUnavailableCoupons/)
  assert.match(orderConfirmPage, /v-if="showUnavailableCoupons"/)
})

test('coupon sheet gives scroll view an explicit height for mini program scrolling', () => {
  assert.match(orderConfirmPage, /\.sheet-panel\s*{[\s\S]*height: 72vh/)
  assert.match(orderConfirmPage, /\.sheet-body\s*{[\s\S]*height: calc\(72vh - 96rpx\)/)
  assert.match(orderConfirmPage, /\.sheet-body\s*{[\s\S]*box-sizing: border-box/)
  assert.match(orderConfirmPage, /\.sheet-body\s*{[\s\S]*env\(safe-area-inset-bottom\)/)
})
