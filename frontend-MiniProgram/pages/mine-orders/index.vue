<template>
  <view class="page mine-sub-page">
    <scroll-view class="status-scroll" scroll-x>
      <view class="status-tabs">
        <view v-for="tab in tabs" :key="tab.value" :class="['status-tab', activeStatus === tab.value ? 'active' : '']" @tap="switchStatus(tab.value)">
          {{ tab.label }}
        </view>
      </view>
    </scroll-view>

    <view class="list">
      <view v-for="order in filteredOrders" :key="order.id" class="order-item" @tap="goDetail(order.id)">
        <view class="order-main">
          <text class="mini-title">{{ order.dishName }}</text>
          <text class="mini-sub">{{ order.canteenName }} · {{ order.merchantName }}</text>
          <text class="mini-sub">订单号 {{ order.orderNo }}</text>
        </view>
        <view class="order-side">
          <text class="history-price">¥{{ order.payAmount }}</text>
          <text class="order-status">{{ orderStatusText(order) }}</text>
          <text v-if="order.takeNo" class="take-no">取餐码 {{ order.takeNo }}</text>
          <button
            v-if="canCancelOrder(order)"
            class="cancel-order-btn"
            :loading="cancellingOrderId === order.id"
            :disabled="cancellingOrderId === order.id"
            @tap.stop="cancelOrderFromList(order)"
          >
            取消订单
          </button>
        </view>
      </view>
      <view v-if="!filteredOrders.length" class="empty">还没有订单记录。</view>
    </view>
  </view>
</template>

<script>
import { cancelOrder, fetchOrders } from '../../services/student.js'

const statusValues = ['all', 'waitingPay', 'preparing', 'completed', 'cancelled']

export default {
  data() {
    return {
      activeStatus: 'all',
      cancellingOrderId: null,
      orders: [],
      tabs: [
        { label: '全部', value: 'all' },
        { label: '待支付', value: 'waitingPay' },
        { label: '待使用', value: 'preparing' },
        { label: '已完成', value: 'completed' },
        { label: '已取消', value: 'cancelled' }
      ]
    }
  },
  computed: {
    filteredOrders() {
      if (this.activeStatus === 'all') return this.orders
      return this.orders.filter((order) => this.matchesStatus(order, this.activeStatus))
    }
  },
  onLoad(options = {}) {
    this.activeStatus = statusValues.includes(options.status) ? options.status : 'all'
  },
  onShow() {
    this.loadOrders()
  },
  methods: {
    switchStatus(status) {
      if (!statusValues.includes(status)) return
      this.activeStatus = status
    },
    async loadOrders() {
      try {
        const data = await fetchOrders({ page: 1, size: 50 })
        this.orders = data.records || []
      } catch (error) {
        uni.showToast({ title: error.message || '订单加载失败', icon: 'none' })
      }
    },
    matchesStatus(order, status) {
      const map = {
        waitingPay: order.orderStatus !== 'CANCELLED' && (order.payStatus === 'UNPAID' || order.orderStatus === 'WAITING_PAY'),
        preparing: order.orderStatus === 'PREPARING',
        completed: order.orderStatus === 'COMPLETED',
        cancelled: order.orderStatus === 'CANCELLED'
      }
      return Boolean(map[status])
    },
    orderStatusText(order) {
      if (!order) return ''
      const map = {
        WAITING_PAY: '待支付',
        PREPARING: '备餐中',
        COMPLETED: '已完成',
        CANCELLED: '已取消'
      }
      if (map[order.orderStatus]) return map[order.orderStatus]
      if (order.payStatus === 'UNPAID') return '待支付'
      return map[order.orderStatus] || order.orderStatus || '订单'
    },
    canCancelOrder(order) {
      return order && order.orderStatus === 'WAITING_PAY' && order.payStatus === 'UNPAID'
    },
    cancelOrderFromList(order) {
      if (!this.canCancelOrder(order) || this.cancellingOrderId) return
      uni.showModal({
        title: '取消订单',
        content: '确定取消这笔待支付订单吗？已使用的优惠券会自动退回。',
        confirmText: '确认取消',
        cancelText: '再想想',
        success: async (result) => {
          if (!result.confirm) return
          this.cancellingOrderId = order.id
          try {
            await cancelOrder(order.id)
            uni.showToast({ title: '订单已取消', icon: 'success' })
            await this.loadOrders()
          } catch (error) {
            uni.showToast({ title: error.message || '取消失败', icon: 'none' })
          } finally {
            this.cancellingOrderId = null
          }
        }
      })
    },
    goDetail(id) {
      if (!id) return
      uni.navigateTo({ url: `/pages/mine-order-detail/index?id=${id}` })
    }
  }
}
</script>

<style>
.status-scroll {
  width: 100%;
  white-space: nowrap;
}

.status-tabs {
  display: inline-flex;
  gap: 14rpx;
  padding-bottom: 4rpx;
}

.status-tab {
  min-width: 126rpx;
  height: 64rpx;
  padding: 0 24rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 999rpx;
  background: #fffdf7;
  color: #8a7a68;
  text-align: center;
  line-height: 64rpx;
  font-size: 24rpx;
  font-weight: 900;
}

.status-tab.active {
  background: #e94b35;
  color: #fffdf7;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  margin-top: 22rpx;
}

.order-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 26rpx;
  background: #fffdf7;
}

.order-main {
  flex: 1;
  min-width: 0;
}

.mini-title {
  display: block;
  color: #241811;
  font-size: 28rpx;
  font-weight: 900;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mini-sub {
  display: block;
  margin-top: 8rpx;
  color: #9d8466;
  font-size: 23rpx;
}

.order-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8rpx;
  margin-left: 18rpx;
}

.history-price {
  color: #e94b35;
  font-size: 29rpx;
  font-weight: 900;
}

.order-status,
.take-no {
  color: #7fbd41;
  font-size: 22rpx;
  font-weight: 900;
}

.take-no {
  color: #8a7a68;
}

.cancel-order-btn {
  min-width: 132rpx;
  height: 54rpx;
  margin: 0;
  padding: 0 20rpx;
  border: 2rpx solid rgba(233, 75, 53, 0.22);
  border-radius: 999rpx;
  background: #fff7f4;
  color: #e94b35;
  font-size: 22rpx;
  font-weight: 900;
  line-height: 50rpx;
}
</style>
