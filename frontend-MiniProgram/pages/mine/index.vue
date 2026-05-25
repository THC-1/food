<template>
  <view class="page mine-page">
    <view class="profile-card">
      <view class="profile-bg-dot one"></view>
      <view class="profile-bg-dot two"></view>
      <view class="avatar" @tap="goEditProfile">
        <image v-if="profile.avatar" :src="avatarUrl(profile.avatar)" mode="aspectFill" />
        <text v-else>{{ avatarInitial }}</text>
      </view>
      <view class="profile-info">
        <text class="nickname">{{ profile.nickname || '未登录同学' }}</text>
        <text class="profile-sub">{{ loggedIn ? `ID ${profile.id || '-'}` : '登录后同步收藏、想吃和订单' }}</text>
      </view>
      <button v-if="!loggedIn" class="login-btn" :loading="isLoggingIn" :disabled="isLoggingIn" @tap="login">登录</button>
      <view v-else class="profile-actions">
        <text class="login-state" @tap="goEditProfile">编辑</text>
        <text class="login-state muted" @tap="logoutNow">登出</text>
      </view>
    </view>

    <view v-if="!loggedIn" class="login-empty">
      <text class="empty-title">先登录，再把你的饭点小宇宙点亮</text>
      <text class="empty-sub">收藏、想吃、抽签记录和订单都会在这里汇总。</text>
    </view>

    <block v-if="loggedIn">
      <view class="stats-card">
        <view class="stat-item" @tap="goFavorites()">
          <text class="stat-value">{{ stats.favorites }}</text>
          <text class="stat-label">收藏</text>
        </view>
        <view class="stat-divider"></view>
        <view class="stat-item" @tap="goFavorites('eatList')">
          <text class="stat-value">{{ stats.eatList }}</text>
          <text class="stat-label">想吃</text>
        </view>
        <view class="stat-divider"></view>
        <view class="stat-item" @tap="goCoupons">
          <text class="stat-value">{{ stats.coupons }}</text>
          <text class="stat-label">优惠券</text>
        </view>
      </view>

      <view class="order-card">
        <view class="section-head">
          <text class="section-title">我的订单</text>
          <text class="section-link" @tap="goOrders()">全部订单 ›</text>
        </view>
        <view class="order-grid">
          <view class="order-entry" @tap="goOrders('waitingPay')">
            <view class="order-icon">付</view>
            <text>待支付</text>
          </view>
          <view class="order-entry" @tap="goOrders('preparing')">
            <view class="order-icon">
              <text>取</text>
              <text v-if="orderCounts.preparing" class="badge">{{ orderCounts.preparing }}</text>
            </view>
            <text>待使用</text>
          </view>
          <view class="order-entry" @tap="goOrders('completed')">
            <view class="order-icon">完</view>
            <text>已完成</text>
          </view>
          <view class="order-entry" @tap="goOrders('cancelled')">
            <view class="order-icon muted-icon">消</view>
            <text>已取消</text>
          </view>
        </view>
      </view>

      <view class="menu-list">
        <view class="menu-item" @tap="goFavorites()">
          <text class="menu-icon">藏</text>
          <text class="menu-label">我的收藏</text>
          <text class="menu-arrow">›</text>
        </view>
        <view class="menu-item" @tap="goHistory">
          <text class="menu-icon green">签</text>
          <text class="menu-label">抽签记录</text>
          <text class="menu-arrow">›</text>
        </view>
        <view class="menu-item" @tap="goMyPosts">
          <text class="menu-icon blue">享</text>
          <text class="menu-label">我的分享</text>
          <text class="menu-arrow">›</text>
        </view>
        <view class="menu-item" @tap="goCanteens">
          <text class="menu-icon green">堂</text>
          <text class="menu-label">食堂列表</text>
          <text class="menu-arrow">›</text>
        </view>
        <view class="menu-item" @tap="goPreferences">
          <text class="menu-icon brown">偏</text>
          <text class="menu-label">偏好设置</text>
          <text class="menu-arrow">›</text>
        </view>
      </view>
    </block>

    <view class="merchant-entry" @tap="goMerchant">
      <view>
        <text class="merchant-title">卖家工作台</text>
        <text class="merchant-sub">管理菜品、发布推荐、处理学生反馈</text>
      </view>
      <text class="merchant-arrow">进入</text>
    </view>
  </view>
</template>

<script>
import { fetchCoupons, fetchEatList, fetchFavorites, fetchOrders, fetchProfile, logout, studentLogin } from '../../services/student.js'
import { assetUrl, hasToken } from '../../utils/request.js'

const favoriteTabs = ['favorite', 'eatList']
const orderStatuses = ['all', 'waitingPay', 'preparing', 'completed', 'cancelled']

export default {
  data() {
    return {
      profile: {},
      loggedIn: false,
      isLoggingIn: false,
      stats: { coupons: 0, favorites: 0, eatList: 0 },
      orderCounts: { waitingPay: 0, preparing: 0, completed: 0, cancelled: 0 }
    }
  },
  computed: {
    avatarInitial() {
      return this.profile.nickname ? this.profile.nickname.slice(0, 1) : '饭'
    }
  },
  onShow() {
    this.refresh()
  },
  methods: {
    refresh() {
      this.loggedIn = hasToken()
      if (!this.loggedIn) {
        this.profile = {}
        this.stats = { coupons: 0, favorites: 0, eatList: 0 }
        this.orderCounts = { waitingPay: 0, preparing: 0, completed: 0, cancelled: 0 }
        return
      }
      this.loadShell()
    },
    async loadShell() {
      await Promise.all([this.loadProfile(), this.loadStats(), this.loadOrderCounts()])
    },
    async loadProfile() {
      try {
        this.profile = (await fetchProfile()) || {}
      } catch (error) {
        uni.showToast({ title: error.message || '资料加载失败', icon: 'none' })
      }
    },
    async loadStats() {
      try {
        const [favorites, eatList, coupons] = await Promise.all([
          fetchFavorites({ size: 1 }),
          fetchEatList({ size: 1 }),
          fetchCoupons('UNUSED')
        ])
        this.stats = {
          favorites: Number(favorites && favorites.total) || 0,
          eatList: Number(eatList && eatList.total) || 0,
          coupons: Array.isArray(coupons) ? coupons.length : 0
        }
      } catch (error) {
        uni.showToast({ title: error.message || '统计加载失败', icon: 'none' })
      }
    },
    async loadOrderCounts() {
      try {
        const data = await fetchOrders({ size: 50 })
        const orders = data.records || []
        this.orderCounts = orders.reduce((counts, order) => {
          if (this.isWaitingPay(order)) counts.waitingPay += 1
          if (order.orderStatus === 'PREPARING') counts.preparing += 1
          if (order.orderStatus === 'COMPLETED') counts.completed += 1
          if (order.orderStatus === 'CANCELLED') counts.cancelled += 1
          return counts
        }, { waitingPay: 0, preparing: 0, completed: 0, cancelled: 0 })
      } catch (error) {
        uni.showToast({ title: error.message || '订单统计失败', icon: 'none' })
      }
    },
    isWaitingPay(order) {
      return order && order.orderStatus !== 'CANCELLED' && (order.payStatus === 'UNPAID' || order.orderStatus === 'WAITING_PAY')
    },
    async login() {
      if (this.isLoggingIn) return
      this.isLoggingIn = true
      try {
        await studentLogin()
        this.loggedIn = true
        await this.loadShell()
        uni.showToast({ title: '登录成功', icon: 'success' })
      } catch (error) {
        uni.showModal({
          title: '登录失败',
          content: error.message || '请稍后再试',
          showCancel: false
        })
      } finally {
        this.isLoggingIn = false
      }
    },
    async logoutNow() {
      await logout()
      this.refresh()
      uni.showToast({ title: '已登出', icon: 'success' })
    },
    avatarUrl(avatar) {
      return assetUrl(avatar)
    },
    goEditProfile() {
      if (!this.loggedIn) return
      uni.navigateTo({ url: '/pages/mine-edit/index' })
    },
    goFavorites(tab = 'favorite') {
      if (!this.loggedIn) return
      const safeTab = favoriteTabs.includes(tab) ? tab : 'favorite'
      uni.navigateTo({ url: safeTab === 'eatList' ? '/pages/mine-favorites/index?tab=eatList' : '/pages/mine-favorites/index' })
    },
    goCoupons() {
      if (!this.loggedIn) return
      uni.navigateTo({ url: '/pages/coupon-draw/index' })
    },
    goOrders(status = 'all') {
      if (!this.loggedIn) return
      const safeStatus = orderStatuses.includes(status) ? status : 'all'
      uni.navigateTo({ url: safeStatus === 'all' ? '/pages/mine-orders/index' : `/pages/mine-orders/index?status=${safeStatus}` })
    },
    goHistory() {
      if (!this.loggedIn) return
      uni.navigateTo({ url: '/pages/mine-history/index' })
    },
    goMyPosts() {
      if (!this.loggedIn) return
      uni.navigateTo({ url: '/pages/mine-posts/index' })
    },
    goCanteens() {
      if (!this.loggedIn) return
      uni.navigateTo({ url: '/pages/canteens/index' })
    },
    goPreferences() {
      if (!this.loggedIn) return
      uni.navigateTo({ url: '/pages/mine-preferences/index' })
    },
    goMerchant() {
      uni.navigateTo({ url: '/pages/merchant/index/index' })
    }
  }
}
</script>

<style>
.profile-card {
  position: relative;
  display: flex;
  align-items: center;
  min-height: 172rpx;
  padding: 28rpx;
  border-radius: 36rpx;
  background: linear-gradient(135deg, #2b2118 0%, #4b2c1f 100%);
  color: #fffdf7;
  overflow: hidden;
}

.profile-bg-dot {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 214, 78, 0.18);
}

.profile-bg-dot.one {
  right: 116rpx;
  top: -44rpx;
  width: 160rpx;
  height: 160rpx;
}

.profile-bg-dot.two {
  right: -36rpx;
  bottom: -70rpx;
  width: 210rpx;
  height: 210rpx;
}

.avatar {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 96rpx;
  height: 96rpx;
  border: 4rpx solid rgba(255, 253, 247, 0.34);
  border-radius: 32rpx;
  background: linear-gradient(135deg, #ffd64e, #e94b35);
  font-size: 40rpx;
  font-weight: 900;
  overflow: hidden;
}

.avatar image {
  width: 100%;
  height: 100%;
}

.profile-info {
  position: relative;
  z-index: 1;
  flex: 1;
  min-width: 0;
  margin-left: 22rpx;
}

.nickname {
  display: block;
  font-size: 34rpx;
  font-weight: 900;
}

.profile-sub {
  display: block;
  margin-top: 10rpx;
  color: rgba(255, 253, 247, 0.7);
  font-size: 24rpx;
}

.login-btn,
.login-state {
  position: relative;
  z-index: 1;
  min-width: 108rpx;
  height: 62rpx;
  border-radius: 999rpx;
  background: #fffdf7;
  color: #e94b35;
  font-size: 24rpx;
  font-weight: 900;
}

.profile-actions {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.login-state {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 18rpx;
  background: rgba(255, 253, 247, 0.16);
  color: #fffdf7;
}

.login-state.muted {
  color: rgba(255, 253, 247, 0.72);
}

.login-empty,
.stats-card,
.order-card,
.menu-list {
  margin-top: 22rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 30rpx;
  background: #fffdf7;
}

.login-empty {
  padding: 28rpx;
}

.empty-title {
  display: block;
  color: #241811;
  font-size: 30rpx;
  font-weight: 900;
}

.empty-sub {
  display: block;
  margin-top: 10rpx;
  color: #8a7a68;
  font-size: 24rpx;
  line-height: 1.45;
}

.stats-card {
  display: flex;
  align-items: center;
  padding: 26rpx 0;
}

.stat-item {
  flex: 1;
  text-align: center;
}

.stat-value {
  display: block;
  color: #241811;
  font-size: 38rpx;
  font-weight: 900;
}

.stat-label {
  display: block;
  margin-top: 8rpx;
  color: #8a7a68;
  font-size: 23rpx;
  font-weight: 800;
}

.stat-divider {
  width: 2rpx;
  height: 54rpx;
  background: rgba(43, 33, 24, 0.08);
}

.order-card {
  padding: 26rpx;
}

.order-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12rpx;
}

.order-entry {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #6f5b46;
  font-size: 23rpx;
  font-weight: 800;
}

.order-icon {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 76rpx;
  height: 76rpx;
  margin-bottom: 12rpx;
  border-radius: 28rpx;
  background: #fff1d1;
  color: #e94b35;
  font-size: 28rpx;
  font-weight: 900;
}

.muted-icon {
  color: #8a7a68;
  background: #f3eadf;
}

.badge {
  position: absolute;
  top: -8rpx;
  right: -10rpx;
  min-width: 30rpx;
  height: 30rpx;
  padding: 0 8rpx;
  border-radius: 999rpx;
  background: #e94b35;
  color: #fffdf7;
  font-size: 18rpx;
  line-height: 30rpx;
  text-align: center;
}

.menu-list {
  overflow: hidden;
}

.menu-item {
  display: flex;
  align-items: center;
  min-height: 92rpx;
  padding: 0 24rpx;
  border-bottom: 2rpx solid rgba(43, 33, 24, 0.06);
}

.menu-item:last-child {
  border-bottom: 0;
}

.menu-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52rpx;
  height: 52rpx;
  margin-right: 18rpx;
  border-radius: 18rpx;
  background: #ffe9e4;
  color: #e94b35;
  font-size: 22rpx;
  font-weight: 900;
}

.menu-icon.green {
  background: #edf7df;
  color: #689f2d;
}

.menu-icon.blue {
  background: #e6f2ff;
  color: #2f7ecb;
}

.menu-icon.brown {
  background: #fff1d1;
  color: #9a6330;
}

.menu-label {
  flex: 1;
  color: #241811;
  font-size: 28rpx;
  font-weight: 900;
}

.menu-arrow {
  color: #b4a38f;
  font-size: 28rpx;
  font-weight: 900;
}

.merchant-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 22rpx;
  padding: 24rpx;
  border-radius: 30rpx;
  background:
    radial-gradient(circle at 18% 20%, rgba(255, 214, 78, 0.4), transparent 120rpx),
    linear-gradient(135deg, #fff1d1 0%, #ff9f43 72%, #e94b35 100%);
}

.merchant-title {
  display: block;
  color: #241811;
  font-size: 30rpx;
  font-weight: 900;
}

.merchant-sub {
  display: block;
  margin-top: 8rpx;
  color: rgba(43, 33, 24, 0.68);
  font-size: 23rpx;
  font-weight: 700;
}

.merchant-arrow {
  flex: 0 0 auto;
  padding: 14rpx 20rpx;
  border-radius: 999rpx;
  background: #fffdf7;
  color: #e94b35;
  font-size: 23rpx;
  font-weight: 900;
}
</style>
