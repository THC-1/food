<template>
  <view class="page order-page">
    <view class="order-card">
      <text class="kicker">幸运点餐</text>
      <text class="title">{{ preview.dishName || '确认订单' }}</text>
      <text class="place">{{ preview.canteenName }} · {{ preview.merchantName }}</text>

      <view class="row">
        <text>数量</text>
        <view class="stepper">
          <text @tap="changeQuantity(-1)">-</text>
          <text>{{ quantity }}</text>
          <text @tap="changeQuantity(1)">+</text>
        </view>
      </view>

      <view class="coupon-row" @tap="openCouponSheet">
        <text>优惠券</text>
        <text class="coupon-value">{{ selectedCoupon ? couponLabel(selectedCoupon) : couponHint() }}</text>
        <text class="arrow">›</text>
      </view>

      <textarea v-model="remark" class="remark" placeholder="备注：少辣、不要葱、打包等" maxlength="120" />

      <view class="price-box">
        <view class="price-row">
          <text>原价</text>
          <text>￥{{ money(preview.originalAmount) }}</text>
        </view>
        <view class="price-row discount">
          <text>优惠</text>
          <text>-￥{{ money(preview.discountAmount) }}</text>
        </view>
        <view class="price-row total">
          <text>实付</text>
          <text>￥{{ money(preview.payAmount) }}</text>
        </view>
      </view>

      <view v-if="!submittedOrder" class="action-group">
        <button class="primary-btn pay-btn" :loading="submitting" :disabled="submitting || cancelling" @tap="submitOrder">提交订单</button>
        <button class="ghost-btn cancel-pay-btn" :loading="cancelling" :disabled="submitting || cancelling" @tap="cancelPayment">取消支付</button>
      </view>
    </view>

    <view v-if="submittedOrder" class="success-card">
      <text class="success-title">订单已提交</text>
      <view class="success-sub order-no-row">
        <text>订单号：{{ submittedOrder.orderNo }}</text>
        <text class="copy-btn" @tap="copyOrderNo">复制</text>
      </view>
      <text class="success-sub">请微信转账 ￥{{ money(submittedOrder.payAmount) }} 到商家，备注订单号</text>
      <text class="success-sub">付款后商家自动确认，请耐心等待</text>
    </view>

    <view v-if="showCouponSheet" class="sheet-overlay" @tap="closeCouponSheet">
      <view class="sheet-panel" @tap.stop>
        <view class="sheet-header">
          <text class="sheet-title">选择优惠券</text>
          <text class="sheet-close" @tap="closeCouponSheet">✕</text>
        </view>
        <scroll-view class="sheet-body" scroll-y>
          <view
            class="coupon-item"
            :class="{ selected: !selectedCoupon }"
            @tap="selectCouponItem(null)"
          >
            <view class="coupon-item-left">
              <text class="coupon-item-name">不使用优惠券</text>
            </view>
            <view v-if="!selectedCoupon" class="check-mark">✓</view>
          </view>
          <view
            v-for="item in availableSheetCoupons"
            :key="item.id"
            class="coupon-item"
            :class="{ selected: selectedCoupon && selectedCoupon.id === item.id }"
            @tap="selectCouponItem(item)"
          >
            <view class="coupon-item-left">
              <text class="coupon-item-name">{{ item.couponName }}</text>
              <text class="coupon-item-desc">{{ couponDesc(item) }}</text>
            </view>
            <view v-if="selectedCoupon && selectedCoupon.id === item.id" class="check-mark">✓</view>
          </view>
          <view
            v-if="unavailableSheetCoupons.length"
            class="unavailable-toggle"
            @tap="toggleUnavailableCoupons"
          >
            <view class="toggle-left">
              <text class="toggle-title">不可用优惠券</text>
              <text class="toggle-count">{{ unavailableSheetCoupons.length }} 张</text>
            </view>
            <text class="toggle-arrow">{{ showUnavailableCoupons ? '⌃' : '⌄' }}</text>
          </view>
          <block v-if="showUnavailableCoupons">
            <view
              v-for="item in unavailableSheetCoupons"
              :key="`unavailable-${item.id}`"
              class="coupon-item disabled"
              @tap="selectCouponItem(item)"
            >
              <view class="coupon-item-left">
                <text class="coupon-item-name">{{ item.couponName }}</text>
                <text class="coupon-item-desc">{{ couponDesc(item) }}</text>
                <text class="coupon-item-reason">{{ item._unavailableReason }}</text>
              </view>
            </view>
          </block>
        </scroll-view>
      </view>
    </view>
  </view>
</template>

<script>
import { cancelOrder, createOrder, fetchCoupons, previewOrder } from '../../services/student.js'
import { hasToken } from '../../utils/request.js'

export default {
  data() {
    return {
      dishId: '',
      recordId: '',
      quantity: 1,
      remark: '',
      coupons: [],
      selectedCoupon: null,
      showCouponSheet: false,
      showUnavailableCoupons: false,
      sheetCoupons: [],
      preview: {},
      submitting: false,
      cancelling: false,
      createdOrder: null,
      submittedOrder: null
    }
  },
  computed: {
    availableSheetCoupons() {
      return this.sheetCoupons.filter((item) => item._available)
    },
    unavailableSheetCoupons() {
      return this.sheetCoupons.filter((item) => !item._available)
    }
  },
  async onLoad(query) {
    this.dishId = query.dishId
    this.recordId = query.recordId || ''
    await this.loadCoupons(query.couponId)
    await this.loadPreview()
  },
  methods: {
    requireLogin() {
      if (hasToken()) return true
      uni.showToast({ title: '请先登录', icon: 'none' })
      setTimeout(() => {
        uni.switchTab({ url: '/pages/mine/index' })
      }, 500)
      return false
    },
    async loadCoupons(preferredCouponId) {
      if (!this.requireLogin()) return
      try {
        this.coupons = await fetchCoupons('UNUSED')
        const preferred = this.coupons.find((item) => String(item.id) === String(preferredCouponId))
        this.selectedCoupon = preferred && this.couponMatchesDish(preferred) ? preferred : null
      } catch (error) {
        this.coupons = []
        this.selectedCoupon = null
      } finally {
        this.buildSheetCoupons()
      }
    },
    async loadPreview(retryWithoutCoupon = true) {
      if (!this.requireLogin() || !this.dishId) return
      if (this.selectedCoupon && !this.couponMatchesDish(this.selectedCoupon)) {
        this.selectedCoupon = null
      }
      try {
        const preview = await previewOrder({
          dishId: Number(this.dishId),
          quantity: this.quantity,
          userCouponId: this.selectedCoupon ? this.selectedCoupon.id : null
        })
        this.preview = preview
        if (this.selectedCoupon && !this.couponMeetsAmount(this.selectedCoupon, preview.originalAmount)) {
          this.selectedCoupon = null
          uni.showToast({ title: '未满足优惠券门槛', icon: 'none' })
          if (retryWithoutCoupon) {
            await this.loadPreview(false)
          }
        }
      } catch (error) {
        if (this.selectedCoupon && retryWithoutCoupon) {
          this.selectedCoupon = null
          uni.showToast({ title: '优惠券不适用于当前订单', icon: 'none' })
          await this.loadPreview(false)
          return
        }
        uni.showToast({ title: error.message || '订单预览失败', icon: 'none' })
      }
      this.buildSheetCoupons()
    },
    changeQuantity(delta) {
      this.quantity = Math.max(1, this.quantity + delta)
      this.loadPreview()
    },
    buildSheetCoupons() {
      const hasPreviewAmount = this.preview.originalAmount !== undefined && this.preview.originalAmount !== null
      const originalAmount = Number(this.preview.originalAmount || 0)
      const sourceCoupons = this.selectedCoupon && !this.coupons.some((item) => String(item.id) === String(this.selectedCoupon.id))
        ? [this.selectedCoupon, ...this.coupons]
        : this.coupons
      this.sheetCoupons = sourceCoupons.map((item) => {
        const matchesDish = this.couponMatchesDish(item)
        const meetsAmount = !hasPreviewAmount || this.couponMeetsAmount(item, originalAmount)
        return {
          ...item,
          _available: matchesDish && meetsAmount,
          _unavailableReason: !matchesDish ? '不适用于当前商品' : hasPreviewAmount && !meetsAmount ? '未满使用门槛' : ''
        }
      }).sort((left, right) => this.couponSortRank(left) - this.couponSortRank(right))
    },
    couponSortRank(coupon) {
      if (this.selectedCoupon && String(coupon.id) === String(this.selectedCoupon.id)) return 0
      if (coupon._available) return 1
      return 2
    },
    openCouponSheet() {
      this.showUnavailableCoupons = false
      this.showCouponSheet = true
    },
    closeCouponSheet() {
      this.showCouponSheet = false
    },
    toggleUnavailableCoupons() {
      this.showUnavailableCoupons = !this.showUnavailableCoupons
    },
    selectCouponItem(coupon) {
      if (coupon && !coupon._available) return
      this.selectedCoupon = coupon
      this.showCouponSheet = false
      this.loadPreview()
    },
    async submitOrder() {
      if (!this.requireLogin() || this.submitting) return
      this.submitting = true
      try {
        this.submittedOrder = await this.ensureOrderCreated()
        uni.showToast({ title: '订单已提交', icon: 'success' })
      } catch (error) {
        uni.showToast({ title: error.message || '支付失败', icon: 'none' })
      } finally {
        this.submitting = false
      }
    },
    cancelPayment() {
      if (this.submitting || this.cancelling) return
      uni.showModal({
        title: '取消支付',
        content: '确定要取消本次支付吗？订单会进入已取消。',
        confirmText: '确定取消',
        cancelText: '继续支付',
        success: async (result) => {
          if (!result.confirm) return
          this.cancelling = true
          try {
            const order = await this.ensureOrderCreated()
            await cancelOrder(order.id)
            uni.showToast({ title: '订单已取消', icon: 'success' })
            setTimeout(() => {
              this.leavePage()
            }, 500)
          } catch (error) {
            uni.showToast({ title: error.message || '取消失败', icon: 'none' })
          } finally {
            this.cancelling = false
          }
        }
      })
    },
    async ensureOrderCreated() {
      if (this.createdOrder) return this.createdOrder
      this.createdOrder = await createOrder({
        dishId: Number(this.dishId),
        quantity: this.quantity,
        userCouponId: this.selectedCoupon ? this.selectedCoupon.id : null,
        sourceLotteryRecordId: this.recordId ? Number(this.recordId) : null,
        remark: this.remark
      })
      return this.createdOrder
    },
    leavePage() {
      const pages = getCurrentPages()
      if (pages.length > 1) {
        uni.navigateBack()
        return
      }
      uni.switchTab({ url: '/pages/index/index' })
    },
    copyOrderNo() {
      uni.setClipboardData({
        data: this.submittedOrder.orderNo,
        success: () => {
          uni.showToast({ title: '已复制订单号', icon: 'success' })
        }
      })
    },
    money(value) {
      return Number(value || 0).toFixed(2)
    },
    couponHint() {
      const hasPreviewAmount = this.preview.originalAmount !== undefined && this.preview.originalAmount !== null
      const availableCount = this.coupons.filter((item) => this.couponMatchesDish(item) && (!hasPreviewAmount || this.couponMeetsAmount(item, this.preview.originalAmount))).length
      return availableCount ? `可用 ${availableCount} 张` : '暂无可用券'
    },
    couponMatchesDish(coupon) {
      if (!coupon) return false
      if (!coupon.scopeType || coupon.scopeType === 'ALL') return true
      if (coupon.scopeType === 'DISH') {
        return String(coupon.scopeDishId) === String(this.dishId)
      }
      if (coupon.scopeType === 'MERCHANT') {
        if (this.preview.merchantId === undefined || this.preview.merchantId === null) {
          return true
        }
        return this.preview.merchantId && String(coupon.scopeMerchantId) === String(this.preview.merchantId)
      }
      return false
    },
    couponMeetsAmount(coupon, originalAmount) {
      const threshold = Number(coupon && coupon.thresholdAmount ? coupon.thresholdAmount : 0)
      return Number(originalAmount || 0) >= threshold
    },
    couponLabel(coupon) {
      const threshold = Number(coupon.thresholdAmount || 0)
      const discount = Number(coupon.discountAmount || 0)
      if (coupon.discountType === 'AMOUNT' && threshold > 0 && discount > 0) {
        return `${coupon.couponName} 满${threshold.toFixed(0)}减${discount.toFixed(0)}`
      }
      if (coupon.discountType === 'RATE' && coupon.discountRate) {
        return `${coupon.couponName} ${Number(coupon.discountRate).toFixed(0)}折`
      }
      return coupon.couponName
    },
    couponDesc(coupon) {
      const threshold = Number(coupon.thresholdAmount || 0)
      if (coupon.discountType === 'AMOUNT') {
        const discount = Number(coupon.discountAmount || 0)
        return threshold > 0 ? `满${threshold.toFixed(0)}减${discount.toFixed(0)}` : `减${discount.toFixed(0)}`
      }
      if (coupon.discountType === 'RATE' && coupon.discountRate) {
        return threshold > 0 ? `满${threshold.toFixed(0)}享${Number(coupon.discountRate).toFixed(0)}折` : `${Number(coupon.discountRate).toFixed(0)}折`
      }
      return ''
    }
  }
}
</script>

<style>
.order-card,
.success-card {
  padding: 30rpx;
  border-radius: 32rpx;
  background: #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.kicker {
  display: block;
  color: #7fbd41;
  font-size: 24rpx;
  font-weight: 900;
}

.title {
  display: block;
  margin-top: 10rpx;
  color: #241811;
  font-size: 42rpx;
  font-weight: 900;
}

.place {
  display: block;
  margin-top: 10rpx;
  color: #8a7a68;
  font-size: 25rpx;
}

.row,
.coupon-row,
.price-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.row,
.coupon-row {
  min-height: 80rpx;
  margin-top: 22rpx;
  color: #5d4a3b;
  font-size: 27rpx;
  font-weight: 800;
}

.stepper {
  display: flex;
  align-items: center;
  height: 58rpx;
  overflow: hidden;
  border-radius: 999rpx;
  background: #fff7ea;
}

.stepper text {
  min-width: 74rpx;
  text-align: center;
  color: #e94b35;
  font-size: 28rpx;
  font-weight: 900;
}

.remark {
  width: 100%;
  height: 150rpx;
  margin-top: 18rpx;
  padding: 20rpx;
  border-radius: 24rpx;
  background: #fff7ea;
  color: #241811;
  font-size: 26rpx;
}

.price-box {
  margin-top: 24rpx;
  padding: 22rpx;
  border-radius: 24rpx;
  background: #fff7ea;
}

.price-row {
  min-height: 52rpx;
  color: #5d4a3b;
  font-size: 25rpx;
}

.discount {
  color: #7fbd41;
}

.total {
  margin-top: 8rpx;
  color: #e94b35;
  font-size: 34rpx;
  font-weight: 900;
}

.action-group {
  margin-top: 28rpx;
}

.cancel-pay-btn {
  margin-top: 18rpx;
  color: #8a7a68;
}

.success-card {
  margin-top: 24rpx;
}

.success-title {
  display: block;
  color: #241811;
  font-size: 34rpx;
  font-weight: 900;
}

.success-sub {
  display: block;
  margin-top: 12rpx;
  color: #5d4a3b;
  font-size: 26rpx;
}

.order-no-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.copy-btn {
  color: #7fbd41;
  font-size: 24rpx;
  font-weight: 700;
  padding: 8rpx 18rpx;
  border: 2rpx solid #7fbd41;
  border-radius: 999rpx;
}

.coupon-value {
  flex: 1;
  text-align: right;
  margin-right: 8rpx;
}

.arrow {
  color: #8a7a68;
  font-size: 32rpx;
}

.sheet-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 999;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.sheet-panel {
  width: 100%;
  height: 72vh;
  max-height: 72vh;
  background: #fffdf7;
  border-radius: 32rpx 32rpx 0 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  animation: slideUp 0.25s ease;
}

@keyframes slideUp {
  from { transform: translateY(100%); }
  to { transform: translateY(0); }
}

.sheet-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 30rpx 30rpx 16rpx;
  border-bottom: 2rpx solid rgba(43, 33, 24, 0.06);
  flex-shrink: 0;
}

.sheet-title {
  font-size: 32rpx;
  font-weight: 900;
  color: #241811;
}

.sheet-close {
  font-size: 36rpx;
  color: #8a7a68;
  padding: 8rpx;
}

.sheet-body {
  height: calc(72vh - 96rpx);
  box-sizing: border-box;
  padding: 12rpx 24rpx calc(40rpx + env(safe-area-inset-bottom));
}

.coupon-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 20rpx;
  margin-top: 12rpx;
  border-radius: 20rpx;
  background: #fff7ea;
  border: 2rpx solid transparent;
}

.coupon-item.selected {
  border-color: #7fbd41;
  background: #f4fbe9;
}

.coupon-item.disabled {
  opacity: 0.45;
}

.unavailable-toggle {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22rpx 20rpx;
  margin-top: 12rpx;
  border-radius: 20rpx;
  background: #fff7ea;
  color: #5d4a3b;
}

.toggle-left {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.toggle-title {
  font-size: 27rpx;
  font-weight: 800;
}

.toggle-count {
  font-size: 24rpx;
  color: #8a7a68;
}

.toggle-arrow {
  color: #8a7a68;
  font-size: 30rpx;
}

.coupon-item-left {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  flex: 1;
}

.coupon-item-name {
  font-size: 28rpx;
  font-weight: 800;
  color: #241811;
}

.coupon-item-desc {
  font-size: 24rpx;
  color: #e94b35;
  font-weight: 700;
}

.coupon-item-reason {
  font-size: 22rpx;
  color: #8a7a68;
}

.check-mark {
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  background: #7fbd41;
  color: #fff;
  font-size: 26rpx;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
</style>
