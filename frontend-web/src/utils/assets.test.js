import test from 'node:test'
import assert from 'node:assert/strict'

import { assetUrl } from './assets.js'

test('assetUrl keeps absolute and data URLs unchanged', () => {
  assert.equal(assetUrl('https://cdn.example.com/dish.png'), 'https://cdn.example.com/dish.png')
  assert.equal(assetUrl('//cdn.example.com/dish.png'), '//cdn.example.com/dish.png')
  assert.equal(assetUrl('data:image/png;base64,abc'), 'data:image/png;base64,abc')
})

test('assetUrl prefixes relative backend asset paths with the web asset base URL', () => {
  assert.equal(assetUrl('/api/v1/assets/preview/dish/cover.png'), '/api/v1/assets/preview/dish/cover.png')
  assert.equal(assetUrl('api/v1/assets/preview/dish/cover.png'), '/api/v1/assets/preview/dish/cover.png')
})

test('assetUrl returns fallback for empty paths', () => {
  assert.equal(assetUrl(''), '/favicon.ico')
  assert.equal(assetUrl(null), '/favicon.ico')
})
