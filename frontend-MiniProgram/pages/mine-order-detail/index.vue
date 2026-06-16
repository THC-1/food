<template>
  <view class="page order-detail-page">
    <view class="status-card">
      <view class="status-badge">
        <text>{{ statusIcon(order) }}</text>
      </view>
      <text class="status-title">{{ orderStatusText(order) }}</text>
      <text class="status-sub">{{ statusSub(order) }}</text>

      <view v-if="order.takeNo" class="take-card">
        <text class="take-label">取餐码</text>
        <text class="take-number">{{ order.takeNo }}</text>
      </view>
    </view>

    <view class="merchant-card">
      <view class="merchant-copy">
        <text class="merchant-name">{{ order.merchantName || '门店' }}</text>
        <text v-if="order.canteenName" class="merchant-place">{{ order.canteenName }}</text>
      </view>
      <view class="merchant-mark">
        <text>店</text>
      </view>
    </view>

    <view class="detail-card">
      <text class="card-title">订单明细</text>
      <view class="dish-row">
        <view class="dish-art">
          <image v-if="coverImage(order)" :src="coverImage(order)" mode="aspectFill" />
          <text v-else>{{ shortName(order.dishName) }}</text>
        </view>
        <view class="dish-copy">
          <text class="dish-name">{{ order.dishName || '订单菜品' }}</text>
          <text v-if="order.remark" class="dish-remark">{{ order.remark }}</text>
        </view>
        <view class="dish-price">
          <text>¥{{ money(order.unitPrice) }}</text>
          <text>x{{ order.quantity || 0 }}</text>
        </view>
      </view>

      <view class="amount-lines">
        <view class="amount-row">
          <text>商品金额</text>
          <text>¥{{ money(order.originalAmount) }}</text>
        </view>
        <view v-if="hasDiscount(order)" class="amount-row discount-row">
          <text>优惠</text>
          <text>-¥{{ money(order.discountAmount) }}</text>
        </view>
        <view class="amount-row total-row">
          <text>合计</text>
          <text>¥{{ money(order.payAmount) }}</text>
        </view>
      </view>
    </view>

    <view class="detail-card info-card">
      <text class="card-title">订单信息</text>
      <view class="info-row">
        <text>订单号码</text>
        <text>{{ order.orderNo || '-' }}</text>
      </view>
      <view class="info-row">
        <text>下单时间</text>
        <text>{{ dateTime(order.createdAt) }}</text>
      </view>
      <view v-if="order.paidAt" class="info-row">
        <text>支付时间</text>
        <text>{{ dateTime(order.paidAt) }}</text>
      </view>
      <view class="info-row">
        <text>支付方式</text>
        <text>{{ payMethodText(order) }}</text>
      </view>
    </view>

    <button v-if="canConfirmPickup" class="primary-btn confirm-pickup" :loading="completing" :disabled="completing" @tap="confirmPickup">确认取餐</button>
    <button v-if="canCancelOrder" class="cancel-order-btn" :loading="cancelling" :disabled="cancelling" @tap="cancelCurrentOrder">取消订单</button>
  </view>
</template>

<script>
import { cancelOrder, completeOrder, fetchOrderDetail } from '../../services/student.js'
import { assetUrl } from '../../utils/request.js'

export default {
  data() {
    return {
      id: '',
      order: {},
      cancelling: false,
      completing: false
    }
  },
  computed: {
    canConfirmPickup() {
      return this.order.orderStatus === 'PREPARING'
    },
    canCancelOrder() {
      return this.order.orderStatus === 'WAITING_PAY' && this.order.payStatus === 'UNPAID'
    }
  },
  onLoad(query = {}) {
    this.id = query.id || ''
    this.loadOrder()
  },
  methods: {
    async loadOrder() {
      if (!this.id) {
        uni.showToast({ title: '缺少订单信息', icon: 'none' })
        return
      }
      try {
        this.order = await fetchOrderDetail(this.id) || {}
      } catch (error) {
        uni.showToast({ title: error.message || '订单详情加载失败', icon: 'none' })
      }
    },
    async confirmPickup() {
      if (!this.canConfirmPickup || this.completing) return
      this.completing = true
      try {
        this.order = await completeOrder(this.id) || this.order
        uni.showToast({ title: '已确认取餐', icon: 'success' })
      } catch (error) {
        uni.showToast({ title: error.message || '确认取餐失败', icon: 'none' })
      } finally {
        this.completing = false
      }
    },
    cancelCurrentOrder() {
      if (!this.canCancelOrder || this.cancelling) return
      uni.showModal({
        title: '取消订单',
        content: '确定取消这笔待支付订单吗？已使用的优惠券会自动退回。',
        confirmText: '确认取消',
        cancelText: '再想想',
        success: async (result) => {
          if (!result.confirm) return
          this.cancelling = true
          try {
            this.order = await cancelOrder(this.id) || this.order
            uni.showToast({ title: '订单已取消', icon: 'success' })
          } catch (error) {
            uni.showToast({ title: error.message || '取消失败', icon: 'none' })
          } finally {
            this.cancelling = false
          }
        }
      })
    },
    orderStatusText(order) {
      const map = {
        WAITING_PAY: '待支付',
        PREPARING: '待取餐',
        COMPLETED: '已完成',
        CANCELLED: '已取消'
      }
      return map[order.orderStatus] || '订单详情'
    },
    statusSub(order) {
      if (order.orderStatus === 'PREPARING' && order.paidAt) {
        return `${dateLabel(order.paidAt)} 已支付，门店正在备餐`
      }
      if (order.orderStatus === 'COMPLETED' && order.completedAt) {
        return `${dateLabel(order.completedAt)} 已完成`
      }
      if (order.orderStatus === 'WAITING_PAY') {
        return '订单等待支付'
      }
      if (order.orderStatus === 'CANCELLED') {
        return '订单已取消'
      }
      return ''
    },
    statusIcon(order) {
      if (order.orderStatus === 'COMPLETED') return '✓'
      if (order.orderStatus === 'CANCELLED') return '×'
      return '⌚'
    },
    payMethodText(order) {
      const map = {
        MOCK: '模拟支付'
      }
      if (order.payStatus === 'UNPAID') return '未支付'
      return map[order.payMethod] || order.payMethod || '-'
    },
    shortName(name) {
      return name ? name.slice(0, 2) : '饭'
    },
    coverImage(order) {
      return assetUrl(order.coverImageUrl)
    },
    money(value) {
      return Number(value || 0).toFixed(2)
    },
    hasDiscount(order) {
      return Number(order.discountAmount || 0) > 0
    },
    dateTime(value) {
      if (!value) return '-'
      return String(value).replace('T', ' ')
    }
  }
}

function dateLabel(value) {
  return value ? String(value).replace('T', ' ') : ''
}
</script>

<style>
.order-detail-page {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.status-card,
.merchant-card,
.detail-card {
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  background: #fffdf7;
}

.status-card {
  padding: 34rpx 26rpx 26rpx;
  border-radius: 34rpx;
  text-align: center;
}

.status-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 86rpx;
  height: 86rpx;
  margin: 0 auto;
  border-radius: 50%;
  background: #ffeadf;
  color: #ff7200;
  font-size: 38rpx;
  font-weight: 900;
}

.status-title {
  display: block;
  margin-top: 18rpx;
  color: #241811;
  font-size: 38rpx;
  font-weight: 900;
}

.status-sub {
  display: block;
  min-height: 34rpx;
  margin-top: 8rpx;
  color: #8a7a68;
  font-size: 24rpx;
}

.take-card {
  margin-top: 26rpx;
  padding: 28rpx 24rpx;
  border: 2rpx solid rgba(233, 75, 53, 0.12);
  border-radius: 32rpx;
  background: #fff8f1;
}

.take-label,
.take-number {
  display: block;
}

.take-label {
  color: #8a7a68;
  font-size: 23rpx;
}

.take-number {
  margin-top: 8rpx;
  color: #a94d00;
  font-size: 58rpx;
  font-weight: 900;
  line-height: 1.15;
}

.merchant-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  min-height: 112rpx;
  padding: 22rpx 24rpx;
  border-radius: 28rpx;
}

.merchant-copy {
  flex: 1;
  min-width: 0;
}

.merchant-name,
.merchant-place,
.card-title,
.dish-name,
.dish-remark,
.dish-price text {
  display: block;
}

.merchant-name {
  color: #241811;
  font-size: 28rpx;
  font-weight: 900;
}

.merchant-place {
  margin-top: 8rpx;
  color: #8a7a68;
  font-size: 23rpx;
}

.merchant-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 70rpx;
  width: 70rpx;
  height: 70rpx;
  border-radius: 50%;
  background: #ffe8d6;
  color: #c85a00;
  font-size: 25rpx;
  font-weight: 900;
}

.detail-card {
  padding: 26rpx;
  border-radius: 30rpx;
}

.card-title {
  color: #241811;
  font-size: 28rpx;
  font-weight: 900;
}

.dish-row {
  display: flex;
  align-items: center;
  gap: 18rpx;
  margin-top: 22rpx;
  padding-bottom: 22rpx;
  border-bottom: 2rpx solid rgba(43, 33, 24, 0.06);
}

.dish-art {
  position: relative;
  display: flex;
  align-items: flex-end;
  flex: 0 0 88rpx;
  width: 88rpx;
  height: 88rpx;
  overflow: hidden;
  padding: 10rpx;
  border-radius: 18rpx;
  background: linear-gradient(145deg, #5d4a3b, #df7b20);
  color: #fffdf7;
  font-size: 22rpx;
  font-weight: 900;
}

.dish-art image {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.dish-art text {
  position: relative;
  z-index: 1;
}

.dish-copy {
  flex: 1;
  min-width: 0;
}

.dish-name {
  overflow: hidden;
  color: #241811;
  font-size: 27rpx;
  font-weight: 900;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dish-remark {
  margin-top: 7rpx;
  overflow: hidden;
  color: #8a7a68;
  font-size: 22rpx;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dish-price {
  flex: 0 0 110rpx;
  text-align: right;
}

.dish-price text:first-child {
  color: #241811;
  font-size: 27rpx;
  font-weight: 900;
}

.dish-price text:last-child {
  margin-top: 6rpx;
  color: #8a7a68;
  font-size: 22rpx;
}

.amount-lines {
  margin-top: 16rpx;
}

.amount-row,
.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
}

.amount-row {
  min-height: 52rpx;
  color: #5d4a3b;
  font-size: 24rpx;
}

.discount-row {
  color: #7fbd41;
}

.total-row {
  margin-top: 6rpx;
  color: #241811;
  font-size: 28rpx;
  font-weight: 900;
}

.total-row text:last-child {
  color: #a94d00;
  font-size: 38rpx;
}

.info-card {
  padding-bottom: 18rpx;
}

.info-row {
  min-height: 58rpx;
  color: #8a7a68;
  font-size: 24rpx;
}

.info-row text:last-child {
  flex: 1;
  color: #241811;
  text-align: right;
  word-break: break-all;
}

.confirm-pickup {
  margin-top: 6rpx;
}

.cancel-order-btn {
  height: 86rpx;
  margin-top: 6rpx;
  border: 2rpx solid rgba(233, 75, 53, 0.22);
  border-radius: 24rpx;
  background: #fff7f4;
  color: #e94b35;
  font-size: 28rpx;
  font-weight: 900;
  line-height: 82rpx;
}
</style>
