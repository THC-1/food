<template>
  <view class="page mine-sub-page">
    <view class="list">
      <view v-for="item in history" :key="item.id" class="history-card" @tap="goLotteryDetail(item)">
        <view>
          <text class="mini-title">{{ item.title }}</text>
          <text class="mini-sub">{{ item.createdAt }} · {{ actionText(item.resultAction) }}</text>
        </view>
        <text class="history-price">¥{{ item.price }}</text>
      </view>
      <view v-if="!history.length" class="empty">还没有抽签记录。</view>
    </view>
  </view>
</template>

<script>
import { fetchLotteryRecords } from '../../services/student.js'

export default {
  data() {
    return {
      history: []
    }
  },
  onShow() {
    this.loadHistory()
  },
  methods: {
    async loadHistory() {
      try {
        const data = await fetchLotteryRecords()
        this.history = data.records || []
      } catch (error) {
        uni.showToast({ title: error.message || '抽签记录加载失败', icon: 'none' })
      }
    },
    actionText(action) {
      const map = { ACCEPT: '就吃它', FAVORITE: '已收藏', SKIP: '跳过' }
      return map[action] || '看过'
    },
    goLotteryDetail(item) {
      if (item.sourceType === 'POST') {
        this.goPostDetail(item.sourceId)
        return
      }
      this.goDetail(item.sourceId)
    },
    goDetail(id) {
      if (!id) return
      uni.navigateTo({ url: `/pages/dish-detail/index?id=${id}` })
    },
    goPostDetail(id) {
      if (!id) return
      uni.navigateTo({ url: `/pages/post-detail/index?id=${id}` })
    }
  }
}
</script>

<style>
.list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.history-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 26rpx;
  background: #fffdf7;
}

.mini-title {
  display: block;
  color: #241811;
  font-size: 28rpx;
  font-weight: 900;
}

.mini-sub {
  display: block;
  margin-top: 8rpx;
  color: #9d8466;
  font-size: 23rpx;
}

.history-price {
  color: #e94b35;
  font-size: 29rpx;
  font-weight: 900;
}
</style>
