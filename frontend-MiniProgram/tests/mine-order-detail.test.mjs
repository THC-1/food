import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'

const pagesConfig = JSON.parse(readFileSync(new URL('../pages.json', import.meta.url), 'utf8'))
const ordersPage = readFileSync(new URL('../pages/mine-orders/index.vue', import.meta.url), 'utf8')
const orderDetailPage = readFileSync(new URL('../pages/mine-order-detail/index.vue', import.meta.url), 'utf8')
const studentService = readFileSync(new URL('../services/student.js', import.meta.url), 'utf8')

test('mine order cards open the order detail page with the order id', () => {
  assert.match(ordersPage, /@tap="goDetail\(order\.id\)"/)
  assert.match(ordersPage, /\/pages\/mine-order-detail\/index\?id=\$\{id\}/)
  assert.doesNotMatch(ordersPage, /goDetail\(order\.dishId\)/)
})

test('mine order detail page is registered and fetches owned order detail', () => {
  const registeredPages = pagesConfig.pages.map((page) => page.path)

  assert.equal(registeredPages.includes('pages/mine-order-detail/index'), true)
  assert.match(studentService, /export function fetchOrderDetail\(id\)/)
  assert.match(studentService, /\/api\/v1\/orders\/\$\{id\}/)
  assert.match(orderDetailPage, /fetchOrderDetail/)
})

test('mine order detail lets preparing orders confirm pickup through the order api', () => {
  assert.match(studentService, /export function completeOrder\(id\)/)
  assert.match(studentService, /\/api\/v1\/orders\/\$\{id\}\/complete/)
  assert.match(orderDetailPage, /v-if="canConfirmPickup"/)
  assert.match(orderDetailPage, />确认取餐</)
  assert.match(orderDetailPage, /completeOrder\(this\.id\)/)
})

test('mine order detail only renders order data already returned by the order api', () => {
  for (const field of ['order.takeNo', 'order.dishName', 'order.orderNo', 'order.createdAt', 'order.payMethod']) {
    assert.match(orderDetailPage, new RegExp(field.replace('.', '\\.')))
  }

  assert.doesNotMatch(orderDetailPage, /二维码|qr-code|qrcode/i)
  assert.doesNotMatch(orderDetailPage, /门店地址|包装费/)
})
