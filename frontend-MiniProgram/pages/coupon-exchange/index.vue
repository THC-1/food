<template>
  <view class="page exchange-page">
    <view class="balance-band">
      <view>
        <text class="balance-label">当前可用积分</text>
        <text class="balance-value">{{ pointBalance }}</text>
      </view>
      <text class="balance-tip">选一张想要的券兑换</text>
    </view>

    <view class="exchange-list">
      <view v-for="item in items" :key="item.id" class="exchange-item">
        <view class="item-ticket">
          <text class="item-name">{{ item.couponName }}</text>
          <text class="item-rule">{{ couponRule(item) }}</text>
          <text class="item-valid">领取后 {{ item.validDays || 0 }} 天内有效</text>
        </view>
        <view class="item-side">
          <text class="item-cost">{{ item.pointCost }}分</text>
          <text class="item-stock">{{ stockText(item) }}</text>
          <button class="redeem-btn" :disabled="redeemingId === item.id || !canRedeem(item)" :loading="redeemingId === item.id" @tap="redeem(item)">
            {{ canRedeem(item) ? '兑换' : '不可兑' }}
          </button>
        </view>
      </view>
      <view v-if="!items.length && !loading" class="empty-list">暂时没有可兑换优惠券</view>
    </view>
  </view>
</template>

<script>
import { fetchCouponExchangeItems, redeemCouponExchangeItem } from '../../services/student.js'
import { hasToken } from '../../utils/request.js'

export default {
  data() {
    return {
      loading: false,
      redeemingId: null,
      pointBalance: 0,
      items: []
    }
  },
  onShow() {
    this.loadItems()
  },
  methods: {
    requireLogin() {
      if (hasToken()) return true
      uni.showToast({ title: '请先登录再兑换', icon: 'none' })
      setTimeout(() => {
        uni.switchTab({ url: '/pages/mine/index' })
      }, 500)
      return false
    },
    async loadItems() {
      if (!this.requireLogin()) return
      this.loading = true
      try {
        const data = await fetchCouponExchangeItems()
        this.pointBalance = data.pointBalance || 0
        this.items = data.items || []
      } catch (error) {
        uni.showToast({ title: error.message || '兑换列表加载失败', icon: 'none' })
      } finally {
        this.loading = false
      }
    },
    async redeem(item) {
      if (!item || this.redeemingId || !this.canRedeem(item) || !this.requireLogin()) return
      this.redeemingId = item.id
      try {
        const data = await redeemCouponExchangeItem(item.id)
        this.pointBalance = data.pointBalance || 0
        uni.showToast({ title: '优惠券兑换成功', icon: 'success' })
        await this.loadItems()
      } catch (error) {
        uni.showToast({ title: error.message || '兑换失败', icon: 'none' })
      } finally {
        this.redeemingId = null
      }
    },
    canRedeem(item) {
      if (!item) return false
      const stockAvailable = item.remainingStock === null || item.remainingStock === undefined || item.remainingStock > 0
      return stockAvailable && this.pointBalance >= (item.pointCost || 0)
    },
    stockText(item) {
      if (item.remainingStock === null || item.remainingStock === undefined) return '不限量'
      return item.remainingStock > 0 ? `剩余 ${item.remainingStock}` : '已兑完'
    },
    couponRule(item) {
      if (!item) return ''
      if (item.discountType === 'RATE') {
        return `${item.discountRate || '-'}折优惠`
      }
      return `满${item.thresholdAmount || 0}减${item.discountAmount || 0}`
    }
  }
}
</script>

<style>
.exchange-page {
  min-height: 100vh;
  padding: 26rpx;
  background: linear-gradient(180deg, #fff0e3 0%, #fff8f2 42%, #fffdf7 100%);
}

.balance-band {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20rpx;
  min-height: 190rpx;
  padding: 30rpx;
  border-radius: 34rpx;
  background: linear-gradient(135deg, #2b2118, #5d4030);
  color: #fffdf7;
  box-shadow: 0 24rpx 50rpx rgba(43, 33, 24, 0.18);
}

.balance-label,
.balance-value,
.balance-tip,
.item-name,
.item-rule,
.item-valid,
.item-cost,
.item-stock {
  display: block;
}

.balance-label {
  color: rgba(255, 253, 247, 0.68);
  font-size: 23rpx;
  font-weight: 800;
}

.balance-value {
  margin-top: 8rpx;
  color: #ffd64e;
  font-size: 62rpx;
  font-weight: 900;
  line-height: 1;
}

.balance-tip {
  max-width: 214rpx;
  color: #fff1d1;
  font-size: 25rpx;
  font-weight: 900;
  line-height: 1.35;
  text-align: right;
}

.exchange-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  margin-top: 24rpx;
}

.exchange-item {
  display: flex;
  align-items: stretch;
  min-height: 220rpx;
  overflow: hidden;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 30rpx;
  background: #fffdf7;
}

.item-ticket {
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: center;
  min-width: 0;
  padding: 28rpx;
  background: linear-gradient(135deg, rgba(255, 239, 214, 0.92), rgba(255, 253, 247, 0.98));
}

.item-name {
  color: #241811;
  font-size: 33rpx;
  font-weight: 900;
  line-height: 1.24;
}

.item-rule {
  margin-top: 12rpx;
  color: #e94b35;
  font-size: 27rpx;
  font-weight: 900;
}

.item-valid {
  margin-top: 10rpx;
  color: #8a7a68;
  font-size: 22rpx;
  font-weight: 800;
}

.item-side {
  display: flex;
  flex: 0 0 190rpx;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 22rpx 18rpx;
  background: #fff5e9;
  border-left: 2rpx dashed rgba(232, 132, 48, 0.26);
}

.item-cost {
  color: #4f8f20;
  font-size: 31rpx;
  font-weight: 900;
}

.item-stock {
  margin-top: 8rpx;
  color: #8a7a68;
  font-size: 21rpx;
  font-weight: 800;
}

.redeem-btn {
  width: 132rpx;
  height: 62rpx;
  margin-top: 16rpx;
  border-radius: 999rpx;
  background: #e94b35;
  color: #fffdf7;
  font-size: 23rpx;
  font-weight: 900;
}

.redeem-btn[disabled] {
  background: #c7b8a8;
}

.empty-list {
  padding: 52rpx 24rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 30rpx;
  background: #fffdf7;
  color: #8a7a68;
  font-size: 25rpx;
  font-weight: 800;
  text-align: center;
}
</style>
