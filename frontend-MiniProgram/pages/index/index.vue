<template>
  <view class="page home-page">
    <view class="hero">
      <text class="hero-title">今天吃什么好呢？</text>
      <text class="hero-subtitle">根据菜品评分，为你先挑最高分的一道。</text>
    </view>

    <view v-if="todayDish" class="today-card" @tap="goDetail(todayDish.id)">
      <view class="today-cover">
        <image v-if="dishImage(todayDish)" :src="dishImage(todayDish)" mode="aspectFill" />
        <text v-else>{{ shortName(todayDish.name) }}</text>
      </view>
      <view class="today-body">
        <text class="today-name">{{ todayDish.name }}</text>
        <text class="today-place">{{ placeText(todayDish) }}</text>
        <view class="today-meta">
          <view class="meta-chip price-chip">
            <text class="meta-icon">¥</text>
            <text>{{ formatPrice(todayDish.price) }}</text>
          </view>
          <view class="meta-chip score-chip">
            <text class="meta-icon">★</text>
            <text>{{ formatScore(todayDish.score) }} 分</text>
          </view>
          <view v-for="tag in displayTags(todayDish)" :key="tag" class="meta-chip taste-tag">
            <text class="meta-icon">#</text>
            <text>{{ tag }}</text>
          </view>
        </view>
        <button class="eat-btn" @tap.stop="goDetail(todayDish.id)">
          <text>就吃这个</text>
        </button>
      </view>
    </view>

    <view v-else class="empty-card">
      <text>{{ loading ? '正在挑今天最值得吃的一道...' : '暂时没有可推荐的菜品' }}</text>
    </view>

    <view class="section taste-section">
      <view class="section-head">
        <text class="section-title">换个口味试试</text>
        <view class="refresh-link" @tap="changeTaste">
          <view class="refresh-icon"></view>
          <text>换一批</text>
        </view>
      </view>
      <view class="taste-grid">
        <view v-for="dish in tasteDishes" :key="dish.id" class="taste-card" @tap="goDetail(dish.id)">
          <view class="taste-cover">
            <image v-if="dishImage(dish)" :src="dishImage(dish)" mode="aspectFill" />
            <text v-else>{{ shortName(dish.name) }}</text>
          </view>
          <text class="taste-name">{{ dish.name }}</text>
          <text class="taste-info">¥{{ formatPrice(dish.price) }} · {{ formatScore(dish.score) }} 分</text>
        </view>
      </view>
      <view v-if="!tasteDishes.length" class="empty">暂无更多菜品</view>
    </view>

    <view class="ai-entry" @tap="goAiRecommend">
      <view class="ai-mark">
        <text>AI</text>
      </view>
      <view class="ai-copy">
        <text class="ai-title">智能推荐</text>
        <text class="ai-subtitle">说说口味、预算和心情</text>
        <text class="ai-subtitle">帮你更快找到想吃的</text>
      </view>
      <button class="ai-button" @tap.stop="goAiRecommend">去试试</button>
    </view>
  </view>
</template>

<script>
import { fetchDishes } from '../../services/student.js'
import { assetUrl } from '../../utils/request.js'

const TASTE_PAGE_SIZE = 3

export default {
  data() {
    return {
      loading: false,
      todayDish: null,
      tasteDishes: [],
      tastePage: 1,
      tasteExhausted: false,
      randomMode: false
    }
  },
  onLoad() {
    this.loadHome()
  },
  methods: {
    async loadHome() {
      this.loading = true
      try {
        const page = await fetchDishes({
          page: 1,
          size: 1,
          status: 'ON_SALE',
          sort: 'score_desc'
        })
        this.todayDish = (page.records || [])[0] || null
        await this.loadTastePage(1)
      } finally {
        this.loading = false
      }
    },
    async loadTastePage(page) {
      const params = {
        page,
        size: TASTE_PAGE_SIZE,
        status: 'ON_SALE',
        sort: 'score_desc'
      }
      if (this.todayDish && this.todayDish.id) {
        params.excludeId = this.todayDish.id
      }
      const data = await fetchDishes(params)
      const records = data.records || []
      if (!records.length && page > 1) {
        await this.loadRandomTaste()
        return
      }
      this.tasteDishes = records
      this.tastePage = page
      this.randomMode = false
      this.tasteExhausted = records.length < TASTE_PAGE_SIZE
    },
    async loadRandomTaste() {
      const params = {
        page: 1,
        size: TASTE_PAGE_SIZE,
        status: 'ON_SALE',
        sort: 'random'
      }
      if (this.todayDish && this.todayDish.id) {
        params.excludeId = this.todayDish.id
      }
      const data = await fetchDishes(params)
      this.tasteDishes = data.records || []
      this.randomMode = true
      this.tasteExhausted = true
    },
    async changeTaste() {
      if (this.loading) return
      this.loading = true
      try {
        if (this.randomMode || this.tasteExhausted) {
          await this.loadRandomTaste()
          return
        }
        await this.loadTastePage(this.tastePage + 1)
      } finally {
        this.loading = false
      }
    },
    shortName(name = '') {
      return name ? name.slice(0, 2) : '饭'
    },
    dishImage(dish) {
      const image = dish && dish.images && dish.images.length ? dish.images[0] : dish.coverImageUrl
      return assetUrl(image)
    },
    placeText(dish) {
      const area = dish.canteenName || '校内'
      const stall = dish.stallName || dish.merchantName || '窗口'
      return `${area} · ${stall}`
    },
    displayTags(dish) {
      const tags = (dish.tags || []).map((tag) => tag.name || tag).filter(Boolean)
      if (tags.length) {
        return tags.slice(0, 2)
      }
      return dish.categoryName ? [dish.categoryName] : []
    },
    formatPrice(value) {
      if (value === undefined || value === null || value === '') {
        return '--'
      }
      const price = Number(value)
      return Number.isInteger(price) ? String(price) : price.toFixed(1)
    },
    formatScore(value) {
      if (value === undefined || value === null || value === '') {
        return '0.0'
      }
      return Number(value).toFixed(1)
    },
    goDishes() {
      uni.navigateTo({ url: '/pages/dishes/index' })
    },
    goDetail(id) {
      if (!id) return
      uni.navigateTo({ url: `/pages/dish-detail/index?id=${id}` })
    },
    goAiRecommend() {
      uni.navigateTo({ url: '/pages/ai-recommend/index' })
    }
  }
}
</script>

<style>
.home-page {
  padding-top: 118rpx;
}

.hero {
  margin-top: 42rpx;
  margin-bottom: 34rpx;
}

.hero-title {
  display: block;
  color: #241811;
  font-size: 46rpx;
  font-weight: 900;
  line-height: 1.12;
}

.hero-subtitle {
  display: block;
  margin-top: 10rpx;
  color: #8a7a68;
  font-size: 24rpx;
  line-height: 1.45;
}

.today-card {
  overflow: hidden;
  border-radius: 30rpx;
  background: #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  box-shadow: 0 22rpx 42rpx rgba(93, 74, 59, 0.12);
}

.today-cover {
  position: relative;
  display: flex;
  align-items: flex-end;
  height: 288rpx;
  padding: 24rpx;
  overflow: hidden;
  background:
    radial-gradient(circle at 76% 22%, rgba(255, 255, 255, 0.72) 0 28rpx, transparent 29rpx),
    linear-gradient(135deg, #ffcf57 0%, #ff7438 58%, #b92319 100%);
  color: #fffdf7;
  font-size: 56rpx;
  font-weight: 900;
}

.today-cover image {
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
}

.today-cover > text {
  position: relative;
  z-index: 1;
}

.today-body {
  padding: 24rpx;
}

.today-name {
  display: block;
  color: #241811;
  font-size: 36rpx;
  font-weight: 900;
}

.today-place {
  display: block;
  margin-top: 16rpx;
  color: #8a7a68;
  font-size: 24rpx;
}

.today-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  column-gap: 24rpx;
  row-gap: 18rpx;
  margin-top: 24rpx;
}

.meta-chip {
  display: flex;
  align-items: center;
  gap: 8rpx;
  min-height: 46rpx;
  padding: 0 16rpx;
  border-radius: 999rpx;
  font-size: 23rpx;
  font-weight: 900;
  box-shadow: inset 0 -2rpx 0 rgba(43, 33, 24, 0.04);
}

.meta-icon {
  font-size: 20rpx;
  font-weight: 900;
}

.price-chip {
  background: linear-gradient(135deg, #fff2e8, #ffe0ca);
  color: #e94b35;
  border: 2rpx solid rgba(233, 75, 53, 0.12);
}

.score-chip {
  background: linear-gradient(135deg, #fff8d6, #ffeaa1);
  color: #9a6b00;
  border: 2rpx solid rgba(255, 174, 31, 0.18);
}

.taste-tag {
  background: #f7fbec;
  color: #4f8f20;
  border: 2rpx solid rgba(127, 189, 65, 0.16);
}

.eat-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 78rpx;
  margin-top: 24rpx;
  border-radius: 22rpx;
  background: linear-gradient(135deg, #ff5a1f, #ff8b21);
  color: #fffdf7;
  font-size: 30rpx;
  font-weight: 900;
  box-shadow: 0 16rpx 28rpx rgba(233, 75, 53, 0.24);
}

.empty-card {
  padding: 54rpx 24rpx;
  border-radius: 28rpx;
  background: #fffdf7;
  color: #8a7a68;
  text-align: center;
  font-size: 26rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.taste-section {
  margin-top: 46rpx;
}

.refresh-link {
  display: flex;
  align-items: center;
  gap: 8rpx;
  color: #e94b35;
  font-size: 24rpx;
  font-weight: 800;
}

.refresh-icon {
  position: relative;
  width: 24rpx;
  height: 24rpx;
  border: 4rpx solid #e94b35;
  border-right-color: transparent;
  border-radius: 50%;
}

.refresh-icon::after {
  content: "";
  position: absolute;
  right: -3rpx;
  top: -6rpx;
  width: 0;
  height: 0;
  border-left: 8rpx solid #e94b35;
  border-top: 6rpx solid transparent;
  border-bottom: 6rpx solid transparent;
  transform: rotate(28deg);
}

.taste-grid {
  display: flex;
  gap: 16rpx;
}

.taste-card {
  flex: 1;
  min-width: 0;
}

.taste-cover {
  position: relative;
  display: flex;
  align-items: flex-end;
  width: 100%;
  height: 154rpx;
  padding: 14rpx;
  overflow: hidden;
  border-radius: 18rpx;
  background: linear-gradient(135deg, #ffd64e, #ff8b4a 58%, #e94b35);
  color: #fffdf7;
  font-size: 34rpx;
  font-weight: 900;
}

.taste-cover image {
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
}

.taste-cover text {
  position: relative;
  z-index: 1;
}

.taste-name {
  display: block;
  margin-top: 10rpx;
  color: #241811;
  font-size: 24rpx;
  font-weight: 900;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.taste-info {
  display: block;
  margin-top: 4rpx;
  color: #8a7a68;
  font-size: 20rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.ai-entry {
  display: flex;
  align-items: center;
  min-height: 108rpx;
  margin-top: 44rpx;
  margin-bottom: 18rpx;
  padding: 18rpx 20rpx;
  border-radius: 20rpx;
  background: linear-gradient(135deg, #fff7f0 0%, #fff3e8 58%, #fff8dc 100%);
  border: 2rpx solid rgba(233, 75, 53, 0.1);
  box-shadow: 0 14rpx 26rpx rgba(233, 75, 53, 0.08);
}

.ai-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 58rpx;
  width: 58rpx;
  height: 58rpx;
  border-radius: 16rpx;
  background: #ff8b21;
  color: #fffdf7;
  font-size: 23rpx;
  font-weight: 900;
  box-shadow: 0 8rpx 16rpx rgba(233, 75, 53, 0.18);
}

.ai-copy {
  flex: 1;
  min-width: 0;
  margin-left: 16rpx;
}

.ai-title {
  display: block;
  color: #2b2b2b;
  font-size: 28rpx;
  font-weight: 900;
}

.ai-subtitle {
  display: block;
  margin-top: 4rpx;
  color: #8a8a8a;
  font-size: 21rpx;
  line-height: 1.25;
}

.ai-button {
  flex: 0 0 112rpx;
  width: 112rpx;
  height: 52rpx;
  margin-left: 16rpx;
  border-radius: 999rpx;
  background: #ff6b21;
  color: #fffdf7;
  font-size: 23rpx;
  font-weight: 900;
  box-shadow: 0 10rpx 18rpx rgba(233, 75, 53, 0.18);
}
</style>
