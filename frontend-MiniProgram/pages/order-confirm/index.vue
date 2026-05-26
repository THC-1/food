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

      <view class="coupon-row" @tap="selectFirstCoupon">
        <text>优惠券</text>
        <text>{{ selectedCoupon ? couponLabel(selectedCoupon) : couponHint() }}</text>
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
          <text>模拟支付</text>
          <text>￥{{ money(preview.payAmount) }}</text>
        </view>
      </view>

      <view v-if="!paidOrder" class="action-group">
        <button class="primary-btn pay-btn" :loading="submitting" :disabled="submitting || cancelling" @tap="submitOrder">提交订单并模拟支付</button>
        <button class="ghost-btn cancel-pay-btn" :loading="cancelling" :disabled="submitting || cancelling" @tap="cancelPayment">取消支付</button>
      </view>
    </view>

    <view v-if="paidOrder" class="success-card">
      <text class="success-title">支付成功</text>
      <text class="success-sub">取餐码：{{ paidOrder.takeNo }}</text>
      <text class="success-sub">{{ paidOrder.merchantName }} 正在备餐中</text>
    </view>
  </view>
</template>

<script>
import { cancelOrder, createOrder, fetchCoupons, mockPayOrder, previewOrder } from '../../services/student.js'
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
      preview: {},
      submitting: false,
      cancelling: false,
      createdOrder: null,
      paidOrder: null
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
    },
    changeQuantity(delta) {
      this.quantity = Math.max(1, this.quantity + delta)
      this.loadPreview()
    },
    selectFirstCoupon() {
      const availableCoupons = this.coupons.filter((item) => this.couponMatchesDish(item) && this.couponMeetsAmount(item, this.preview.originalAmount))
      if (!availableCoupons.length) {
        uni.showToast({ title: '暂无满足条件的优惠券', icon: 'none' })
        return
      }
      const currentIndex = this.selectedCoupon ? availableCoupons.findIndex((item) => item.id === this.selectedCoupon.id) : -1
      this.selectedCoupon = availableCoupons[(currentIndex + 1) % availableCoupons.length]
      this.loadPreview()
    },
    async submitOrder() {
      if (!this.requireLogin() || this.submitting) return
      this.submitting = true
      try {
        const order = await this.ensureOrderCreated()
        this.paidOrder = await mockPayOrder(order.id)
        uni.showToast({ title: '模拟支付成功', icon: 'success' })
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
    money(value) {
      return Number(value || 0).toFixed(2)
    },
    couponHint() {
      const availableCount = this.coupons.filter((item) => this.couponMatchesDish(item) && this.couponMeetsAmount(item, this.preview.originalAmount)).length
      return availableCount ? `可用 ${availableCount} 张` : '暂无可用券'
    },
    couponMatchesDish(coupon) {
      if (!coupon) return false
      if (!coupon.scopeType || coupon.scopeType === 'ALL') return true
      if (coupon.scopeType === 'DISH') {
        return String(coupon.scopeDishId) === String(this.dishId)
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
      return coupon.couponName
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
</style>
