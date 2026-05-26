<template>
  <view class="page settlement-page">
    <!-- Header Summary Card -->
    <view class="balance-card">
      <text class="balance-eyebrow">可提现余额</text>
      <text class="balance-value">¥{{ formattedBalance }}</text>
      <text class="balance-sub">累计结算 ¥{{ formattedTotalSettled }}</text>
    </view>

    <!-- Section Header -->
    <view class="section">
      <view class="section-head">
        <text class="section-title">结算明细</text>
      </view>
    </view>

    <!-- Loading State -->
    <view v-if="loading" class="empty">加载中...</view>

    <!-- Empty State -->
    <view v-else-if="!ledgerList.length" class="empty">暂无结算记录</view>

    <!-- Ledger List -->
    <scroll-view v-else scroll-y class="ledger-scroll" @scrolltolower="loadMore">
      <view class="ledger-list">
        <view v-for="item in ledgerList" :key="item.orderNo" class="ledger-card">
          <view class="ledger-row">
            <text class="ledger-label">订单号</text>
            <text class="ledger-value mono">{{ item.orderNo }}</text>
          </view>
          <view class="ledger-row">
            <text class="ledger-label">菜品</text>
            <text class="ledger-value">{{ item.dishName }}</text>
          </view>
          <view class="ledger-row">
            <text class="ledger-label">实付</text>
            <text class="ledger-value accent">¥{{ formatAmount(item.payAmount) }}</text>
          </view>
          <view class="ledger-row">
            <text class="ledger-label">结算金额</text>
            <text class="ledger-value accent">¥{{ formatAmount(item.settlementAmount) }}</text>
          </view>
          <view class="ledger-row">
            <text class="ledger-label">结算后余额</text>
            <text class="ledger-value">¥{{ formatAmount(item.balanceAfter) }}</text>
          </view>
          <view class="ledger-row">
            <text class="ledger-label">到账时间</text>
            <text class="ledger-value">{{ formatDateTime(item.settledAt) }}</text>
          </view>
        </view>
      </view>

      <!-- Load More Indicator -->
      <view v-if="loadingMore" class="empty">加载中...</view>
    </scroll-view>
  </view>
</template>

<script>
import {
  fetchSettlementAccount,
  fetchSettlementLedger
} from '../../../services/merchant.js'

export default {
  data() {
    return {
      loading: true,
      loadingMore: false,
      page: 1,
      hasMore: true,
      ledgerList: [],
      account: { availableBalance: 0, totalSettledAmount: 0 }
    }
  },
  computed: {
    formattedBalance() {
      return Number(this.account.availableBalance || 0).toFixed(2)
    },
    formattedTotalSettled() {
      return Number(this.account.totalSettledAmount || 0).toFixed(2)
    }
  },
  onLoad() {
    this.fetchData()
  },
  methods: {
    async fetchData() {
      this.loading = true
      try {
        await Promise.all([
          this.fetchAccount(),
          this.fetchFirstPage()
        ])
      } catch (e) {
        console.error('fetchData error', e)
      } finally {
        this.loading = false
      }
    },
    async fetchAccount() {
      try {
        this.account = await fetchSettlementAccount()
      } catch (e) {
        console.error('fetchSettlementAccount error', e)
        // Keep default zero values on failure
      }
    },
    async fetchFirstPage() {
      this.page = 1
      try {
        const data = await fetchSettlementLedger(1, 20)
        this.ledgerList = this.extractRecords(data)
        this.hasMore = this.ledgerList.length >= 20
      } catch (e) {
        console.error('fetchSettlementLedger error', e)
        this.ledgerList = []
        this.hasMore = false
      }
    },
    async loadMore() {
      if (!this.hasMore || this.loadingMore) return
      this.loadingMore = true
      try {
        const nextPage = this.page + 1
        const data = await fetchSettlementLedger(nextPage, 20)
        const records = this.extractRecords(data)
        if (records.length) {
          this.ledgerList = [...this.ledgerList, ...records]
          this.page = nextPage
        }
        this.hasMore = records.length >= 20
      } catch (e) {
        console.error('loadMore error', e)
      } finally {
        this.loadingMore = false
      }
    },
    extractRecords(data) {
      if (Array.isArray(data)) return data
      if (data && Array.isArray(data.records)) return data.records
      if (data && Array.isArray(data.content)) return data.content
      return []
    },
    formatAmount(value) {
      return Number(value || 0).toFixed(2)
    },
    formatDateTime(datetime) {
      if (!datetime) return ''
      try {
        const d = new Date(datetime)
        if (isNaN(d.getTime())) return datetime
        const year = d.getFullYear()
        const month = String(d.getMonth() + 1).padStart(2, '0')
        const day = String(d.getDate()).padStart(2, '0')
        const hours = String(d.getHours()).padStart(2, '0')
        const minutes = String(d.getMinutes()).padStart(2, '0')
        return `${year}-${month}-${day} ${hours}:${minutes}`
      } catch (e) {
        return datetime
      }
    }
  }
}
</script>

<style>
.settlement-page {
  padding-top: 24rpx;
}

/* Balance Header Card */
.balance-card {
  padding: 32rpx;
  border-radius: 34rpx;
  background:
    radial-gradient(circle at 18% 14%, rgba(255, 214, 78, 0.72), transparent 160rpx),
    linear-gradient(135deg, #fff0b8 0%, #ff9657 58%, #e94b35 100%);
  box-shadow: 0 22rpx 42rpx rgba(233, 75, 53, 0.2);
}

.balance-eyebrow {
  display: block;
  color: rgba(43, 33, 24, 0.65);
  font-size: 24rpx;
  font-weight: 700;
}

.balance-value {
  display: block;
  margin-top: 8rpx;
  color: #241811;
  font-size: 60rpx;
  font-weight: 900;
  line-height: 1.08;
  letter-spacing: -2rpx;
}

.balance-sub {
  display: block;
  margin-top: 14rpx;
  color: rgba(43, 33, 24, 0.55);
  font-size: 24rpx;
  font-weight: 600;
}

/* Scroll View Container */
.ledger-scroll {
  height: calc(100vh - 320rpx);
}

/* Ledger List */
.ledger-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

/* Ledger Card */
.ledger-card {
  padding: 24rpx;
  border-radius: 30rpx;
  background: #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.ledger-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 46rpx;
}

.ledger-label {
  color: #8a7a68;
  font-size: 24rpx;
  font-weight: 700;
}

.ledger-value {
  color: #241811;
  font-size: 26rpx;
  font-weight: 700;
  text-align: right;
  max-width: 380rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.ledger-value.accent {
  color: #e94b35;
}

.ledger-value.mono {
  font-size: 23rpx;
  color: #5d4a3b;
}
</style>
