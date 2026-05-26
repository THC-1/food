<template>
  <view class="page coupon-page">
    <view class="draw-hero">
      <view class="hero-head">
        <view>
          <text class="hero-kicker">每日福利</text>
          <text class="hero-title">抽一张今天的优惠券</text>
        </view>
        <view class="point-pill">
          <text class="point-label">积分</text>
          <text class="point-value">{{ pointBalance }}</text>
        </view>
      </view>

      <view class="coupon-machine" :class="{ idle: !canDrawToday, drawing }">
        <view class="coupon-cut left"></view>
        <view class="coupon-cut right"></view>
        <view class="coupon-copy">
          <text class="coupon-mark">{{ canDrawToday ? '今日可抽' : '今日已抽' }}</text>
          <text class="coupon-main">{{ rewardTitle }}</text>
          <text class="coupon-sub">{{ rewardHint }}</text>
        </view>
      </view>

      <button class="draw-btn" :disabled="drawing || !canDrawToday" :loading="drawing" @tap="drawNow">
        {{ canDrawToday ? '立即抽券' : '明天再来' }}
      </button>
    </view>

    <view v-if="todayResult" class="result-strip">
      <text class="strip-title">{{ todayResult.resultType === 'POINT_COMPENSATION' ? '本次获得积分' : '优惠券已入账' }}</text>
      <text class="strip-value">{{ resultSummary(todayResult) }}</text>
    </view>

    <view class="exchange-panel">
      <view class="section-head">
        <view>
          <text class="section-title">积分换券</text>
          <text class="section-sub">没抽中也会攒积分，够了就自己选券。</text>
        </view>
        <button class="exchange-link" @tap="goExchange">去兑换</button>
      </view>

      <view v-if="exchangePreview.length" class="preview-list">
        <view v-for="item in exchangePreview" :key="item.id" class="preview-item">
          <view>
            <text class="preview-name">{{ item.couponName }}</text>
            <text class="preview-rule">{{ couponRule(item) }}</text>
          </view>
          <text class="preview-cost">{{ item.pointCost }}分</text>
        </view>
      </view>
      <view v-else class="empty-preview">可兑换优惠券准备中</view>
    </view>
  </view>
</template>

<script>
import { drawDailyCoupon, fetchCouponDrawHome } from '../../services/student.js'
import { hasToken } from '../../utils/request.js'

export default {
  data() {
    return {
      canDrawToday: false,
      drawing: false,
      todayResult: null,
      pointBalance: 0,
      exchangePreview: []
    }
  },
  onShow() {
    this.loadHome()
  },
  computed: {
    rewardTitle() {
      if (!this.todayResult) return '优惠券盲盒'
      if (this.todayResult.resultType === 'POINT_COMPENSATION') {
        return `+${this.todayResult.pointAmount || 0} 积分`
      }
      return this.todayResult.coupon ? this.todayResult.coupon.couponName : '优惠券已发放'
    },
    rewardHint() {
      if (this.canDrawToday) return '每天一次，券池每日刷新'
      if (this.todayResult && this.todayResult.resultType === 'POINT_COMPENSATION') {
        return '积分可以攒着换指定优惠券'
      }
      return '明天再来试试手气'
    }
  },
  methods: {
    requireLogin() {
      if (hasToken()) return true
      uni.showToast({ title: '请先登录再抽券', icon: 'none' })
      setTimeout(() => {
        uni.switchTab({ url: '/pages/mine/index' })
      }, 500)
      return false
    },
    async loadHome() {
      if (!this.requireLogin()) return
      try {
        const data = await fetchCouponDrawHome()
        this.applyHome(data)
      } catch (error) {
        uni.showToast({ title: error.message || '优惠券活动加载失败', icon: 'none' })
      }
    },
    async drawNow() {
      if (this.drawing || !this.canDrawToday || !this.requireLogin()) return
      this.drawing = true
      try {
        const result = await drawDailyCoupon()
        this.todayResult = result || null
        this.canDrawToday = false
        if (result && result.pointBalance !== undefined && result.pointBalance !== null) {
          this.pointBalance = result.pointBalance
        }
        uni.showToast({ title: this.toastText(result), icon: 'none' })
        await this.refreshPreview()
      } catch (error) {
        uni.showToast({ title: error.message || '抽券失败', icon: 'none' })
      } finally {
        this.drawing = false
      }
    },
    async refreshPreview() {
      try {
        const data = await fetchCouponDrawHome()
        this.applyHome(data)
      } catch (error) {
        // Keep the draw result on screen even if the follow-up refresh fails.
      }
    },
    applyHome(data = {}) {
      this.canDrawToday = !!data.canDrawToday
      this.todayResult = data.todayResult || this.todayResult
      this.pointBalance = data.pointBalance || 0
      this.exchangePreview = data.exchangePreview || []
    },
    resultSummary(result) {
      if (!result) return ''
      if (result.resultType === 'POINT_COMPENSATION') {
        return `+${result.pointAmount || 0} 积分`
      }
      return result.coupon ? result.coupon.couponName : '优惠券'
    },
    toastText(result) {
      if (result && result.resultType === 'POINT_COMPENSATION') {
        return `没抽中，补偿 ${result.pointAmount || 0} 积分`
      }
      return '抽到优惠券了'
    },
    couponRule(item) {
      if (!item) return ''
      if (item.discountType === 'RATE') {
        return `${item.discountRate || '-'}折券`
      }
      return `满${item.thresholdAmount || 0}减${item.discountAmount || 0}`
    },
    goExchange() {
      uni.navigateTo({ url: '/pages/coupon-exchange/index' })
    }
  }
}
</script>

<style>
.coupon-page {
  min-height: 100vh;
  padding: 28rpx 26rpx 72rpx;
  background:
    radial-gradient(circle at 86% 8%, rgba(255, 220, 111, 0.72), transparent 220rpx),
    linear-gradient(180deg, #fff0e3 0%, #fff9f2 52%, #fffdf7 100%);
}

.draw-hero {
  padding: 30rpx;
  border-radius: 36rpx;
  background: #2b2118;
  color: #fffdf7;
  box-shadow: 0 28rpx 58rpx rgba(43, 33, 24, 0.2);
}

.hero-head,
.section-head,
.preview-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hero-kicker,
.hero-title,
.point-label,
.point-value,
.coupon-mark,
.coupon-main,
.coupon-sub,
.strip-title,
.strip-value,
.section-title,
.section-sub,
.preview-name,
.preview-rule {
  display: block;
}

.hero-kicker {
  color: #ffd64e;
  font-size: 22rpx;
  font-weight: 900;
}

.hero-title {
  margin-top: 8rpx;
  font-size: 38rpx;
  font-weight: 900;
  line-height: 1.22;
}

.point-pill {
  min-width: 112rpx;
  padding: 14rpx 18rpx;
  border-radius: 24rpx;
  background: rgba(255, 253, 247, 0.12);
  text-align: right;
}

.point-label {
  color: rgba(255, 253, 247, 0.62);
  font-size: 20rpx;
  font-weight: 800;
}

.point-value {
  margin-top: 2rpx;
  color: #ffd64e;
  font-size: 32rpx;
  font-weight: 900;
}

.coupon-machine {
  position: relative;
  min-height: 312rpx;
  margin-top: 34rpx;
  padding: 42rpx 48rpx;
  overflow: hidden;
  border-radius: 34rpx;
  background:
    linear-gradient(135deg, rgba(255, 253, 247, 0.94), rgba(255, 228, 188, 0.98)),
    #fff1d1;
  color: #2b2118;
  box-shadow: inset 0 0 0 4rpx rgba(255, 255, 255, 0.76);
}

.coupon-machine.drawing {
  animation: coupon-pulse 0.7s ease-in-out infinite;
}

.coupon-machine.idle {
  background:
    linear-gradient(135deg, rgba(255, 253, 247, 0.94), rgba(234, 225, 214, 0.98)),
    #f4eadc;
}

.coupon-cut {
  position: absolute;
  top: 50%;
  width: 54rpx;
  height: 54rpx;
  border-radius: 50%;
  background: #2b2118;
  transform: translateY(-50%);
}

.coupon-cut.left {
  left: -27rpx;
}

.coupon-cut.right {
  right: -27rpx;
}

.coupon-copy {
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-height: 228rpx;
}

.coupon-mark {
  color: #e94b35;
  font-size: 22rpx;
  font-weight: 900;
}

.coupon-main {
  margin-top: 18rpx;
  font-size: 54rpx;
  font-weight: 900;
  line-height: 1.12;
}

.coupon-sub {
  margin-top: 16rpx;
  color: #7b6046;
  font-size: 24rpx;
  font-weight: 800;
}

.draw-btn {
  height: 92rpx;
  margin-top: 28rpx;
  border-radius: 30rpx;
  background: linear-gradient(135deg, #ff7200, #e94b35);
  color: #fffdf7;
  font-size: 30rpx;
  font-weight: 900;
}

.draw-btn[disabled] {
  background: #827568;
  color: rgba(255, 253, 247, 0.82);
}

.result-strip,
.exchange-panel {
  margin-top: 24rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  background: #fffdf7;
}

.result-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 110rpx;
  padding: 22rpx 24rpx;
  border-radius: 28rpx;
}

.strip-title {
  color: #7b6046;
  font-size: 24rpx;
  font-weight: 800;
}

.strip-value {
  color: #e94b35;
  font-size: 30rpx;
  font-weight: 900;
}

.exchange-panel {
  padding: 26rpx;
  border-radius: 30rpx;
}

.section-head {
  gap: 18rpx;
}

.section-title {
  color: #241811;
  font-size: 31rpx;
  font-weight: 900;
}

.section-sub {
  margin-top: 8rpx;
  color: #8a7a68;
  font-size: 22rpx;
  line-height: 1.4;
}

.exchange-link {
  flex: 0 0 132rpx;
  height: 62rpx;
  border-radius: 999rpx;
  background: #fff1d1;
  color: #e94b35;
  font-size: 23rpx;
  font-weight: 900;
}

.preview-list {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
  margin-top: 24rpx;
}

.preview-item {
  min-height: 92rpx;
  padding: 18rpx 20rpx;
  border-radius: 24rpx;
  background: #fff5e9;
}

.preview-name {
  color: #241811;
  font-size: 26rpx;
  font-weight: 900;
}

.preview-rule {
  margin-top: 6rpx;
  color: #8a7a68;
  font-size: 21rpx;
  font-weight: 800;
}

.preview-cost {
  flex: 0 0 auto;
  margin-left: 18rpx;
  color: #4f8f20;
  font-size: 25rpx;
  font-weight: 900;
}

.empty-preview {
  margin-top: 24rpx;
  padding: 28rpx 20rpx;
  border-radius: 24rpx;
  background: #fff5e9;
  color: #8a7a68;
  font-size: 24rpx;
  font-weight: 800;
  text-align: center;
}

@keyframes coupon-pulse {
  0%,
  100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.02);
  }
}
</style>
