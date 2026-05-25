import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'

const aiRecommendPage = readFileSync(new URL('../pages/ai-recommend/index.vue', import.meta.url), 'utf8')

test('AI recommendation card student action enters order flow', () => {
  assert.match(
    aiRecommendPage,
    /<button v-if="!isMerchant" class="want-btn" @tap\.stop="goOrder\(dish\)">下单<\/button>/
  )
  assert.match(aiRecommendPage, /goOrder\(dish\)\s*{[\s\S]*\/pages\/order-confirm\/index\?dishId=\$\{dish\.dishId\}/)
  assert.doesNotMatch(aiRecommendPage, /@tap\.stop="wantEat\(dish\)"/)
})
