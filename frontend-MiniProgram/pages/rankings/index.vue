<template>
  <view class="page rankings-page">
    <view class="ranking-hero">
      <text class="hero-title">排行榜</text>
      <text class="hero-subtitle">看看校园里最近最值得吃的菜。</text>
    </view>

    <view class="rank-tabs">
      <view
        v-for="item in rankingTypes"
        :key="item.value"
        :class="['rank-tab', activeType === item.value ? 'active' : '']"
        @tap="switchType(item.value)"
      >
        <text>{{ item.label }}</text>
      </view>
    </view>

    <view class="rank-list">
      <view v-for="dish in dishes" :key="dish.id" class="rank-item" @tap="goDetail(dish.id)">
        <view class="rank-no">{{ dish.rank }}</view>
        <view class="food-art dish-art">
          <image v-if="dishImage(dish)" :src="dishImage(dish)" mode="aspectFill" />
          <text v-else>{{ shortName(dish.name) }}</text>
        </view>
        <view class="dish-info">
          <view class="dish-title-row">
            <text class="dish-name">{{ dish.name }}</text>
            <text class="dish-price">¥{{ formatPrice(dish.price) }}</text>
          </view>
          <text class="dish-desc">{{ dish.description }}</text>
          <view class="dish-bottom">
            <text>{{ dish.canteenName || '校内' }} · {{ dish.stallName || dish.merchantName || '窗口' }}</text>
            <text>{{ formatScore(dish.score) }} 分</text>
          </view>
        </view>
      </view>
    </view>

    <view v-if="loading" class="empty">正在加载榜单...</view>
    <view v-else-if="!dishes.length" class="empty">暂时没有榜单数据</view>
  </view>
</template>

<script>
import { fetchRanking } from '../../services/student.js'
import { assetUrl } from '../../utils/request.js'

export default {
  data() {
    return {
      loading: false,
      activeType: 'top-rated',
      dishes: [],
      rankingTypes: [
        { label: '好评榜', value: 'top-rated' },
        { label: '热门榜', value: 'popular' },
        { label: '收藏榜', value: 'most-favorited' },
        { label: '性价比榜', value: 'best-value' },
        { label: '新品榜', value: 'new-dishes' },
        { label: '待改进榜', value: 'most-feedback' }
      ]
    }
  },
  onLoad() {
    this.loadRanking()
  },
  methods: {
    async loadRanking() {
      this.loading = true
      try {
        const ranks = await fetchRanking(this.activeType)
        this.dishes = (ranks || []).map((item) => ({
          id: item.dishId,
          rank: item.rank,
          name: item.dishName,
          price: item.price,
          score: item.score,
          coverImageUrl: item.coverImageUrl,
          canteenName: item.canteenName,
          stallName: item.stallName,
          merchantName: item.merchantName,
          description: `${item.favoriteCount || 0} 人收藏，榜单第 ${item.rank} 名`
        }))
      } finally {
        this.loading = false
      }
    },
    switchType(type) {
      if (this.activeType === type || this.loading) return
      this.activeType = type
      this.loadRanking()
    },
    shortName(name = '') {
      return name ? name.slice(0, 2) : '榜'
    },
    dishImage(dish) {
      return assetUrl(dish && dish.coverImageUrl)
    },
    formatPrice(value) {
      if (value === undefined || value === null || value === '') return '--'
      const price = Number(value)
      return Number.isInteger(price) ? String(price) : price.toFixed(1)
    },
    formatScore(value) {
      if (value === undefined || value === null || value === '') return '0.0'
      return Number(value).toFixed(1)
    },
    goDetail(id) {
      if (!id) return
      uni.navigateTo({ url: `/pages/dish-detail/index?id=${id}` })
    }
  }
}
</script>

<style>
.ranking-hero {
  margin-bottom: 24rpx;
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

.rank-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  padding: 18rpx;
  border-radius: 28rpx;
  background: rgba(255, 253, 247, 0.72);
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.rank-tab {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 144rpx;
  height: 58rpx;
  padding: 0 18rpx;
  border-radius: 18rpx;
  background: #fffdf7;
  color: #8a7a68;
  font-size: 23rpx;
  font-weight: 800;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.rank-tab.active {
  background: #fff1d1;
  color: #e94b35;
  border-color: rgba(233, 75, 53, 0.18);
}

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  margin-top: 24rpx;
}

.rank-item {
  display: flex;
  align-items: center;
  padding: 20rpx;
  border-radius: 30rpx;
  background: #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.rank-no {
  flex: 0 0 52rpx;
  width: 52rpx;
  height: 52rpx;
  margin-right: 16rpx;
  border-radius: 18rpx;
  background: #fff1d1;
  color: #e94b35;
  font-size: 24rpx;
  font-weight: 900;
}

.dish-art {
  display: flex;
  align-items: flex-end;
  flex: 0 0 144rpx;
  width: 144rpx;
  height: 144rpx;
  padding: 16rpx;
  color: #fffdf7;
  font-size: 32rpx;
  font-weight: 900;
}

.dish-art image {
  position: absolute;
  left: 0;
  top: 0;
  z-index: 0;
  width: 100%;
  height: 100%;
}

.dish-art text {
  position: relative;
  z-index: 1;
}

.dish-art::after {
  display: none;
}

.dish-info {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
}

.dish-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.dish-name {
  flex: 1;
  color: #241811;
  font-size: 30rpx;
  font-weight: 900;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.dish-price {
  margin-left: 16rpx;
  color: #e94b35;
  font-size: 29rpx;
  font-weight: 900;
}

.dish-desc {
  display: block;
  margin-top: 8rpx;
  color: #6f5e4e;
  font-size: 24rpx;
  line-height: 1.35;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.dish-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14rpx;
  color: #9d8466;
  font-size: 21rpx;
}
</style>
