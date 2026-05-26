<template>
  <view class="page lottery-page">
    <view class="lottery-titlebar">
      <view class="title-copy">
        <text class="page-title">帮我决定吃什么</text>
        <text class="page-subtitle">轻轻一抽，美味即刻揭晓～</text>
      </view>
      <button class="rules-btn" @tap="openRules">规则</button>
    </view>

    <view class="blindbox-stage">
      <view class="spark spark-left"></view>
      <view class="spark spark-right"></view>
      <view class="spark spark-bottom"></view>
      <view class="mascot-dot">
        <view class="mascot-face">
          <view class="mascot-eye"></view>
          <view class="mascot-eye"></view>
        </view>
        <view class="mascot-smile"></view>
      </view>

      <view class="draw-box" :class="{ spinning, revealing: revealActive }" @tap="draw">
        <view class="box-word">EAT</view>
        <view class="box-shell">
          <view class="box-gift">
            <view class="gift-loop left"></view>
            <view class="gift-loop right"></view>
            <view class="gift-lid"></view>
            <view class="gift-body"></view>
            <view class="gift-ribbon"></view>
          </view>
        </view>
      </view>

      <view v-if="revealCardVisible && result" class="reveal-card">
        <view class="reveal-card-art">
          <image v-if="resultImage(result)" :src="resultImage(result)" mode="aspectFill" />
          <text v-else>{{ shortName(result.title) }}</text>
        </view>
        <view class="reveal-card-copy">
          <text class="reveal-card-label">抽到啦</text>
          <text class="reveal-card-title">{{ result.title }}</text>
        </view>
      </view>

      <view v-if="revealActive" class="reveal-glow">
        <view class="reveal-ring"></view>
        <view class="reveal-star reveal-star-one"></view>
        <view class="reveal-star reveal-star-two"></view>
        <view class="reveal-star reveal-star-three"></view>
      </view>

      <button class="open-box-btn" :class="{ disabled: spinning }" @tap="draw">
        <text>{{ spinning ? '正在开盒' : '开启美食盲盒' }}</text>
      </button>
    </view>

    <view class="coupon-float-entry" @tap="goCouponDraw">
      <text class="coupon-float-kicker">每日福利</text>
      <text class="coupon-float-title">抽优惠券</text>
    </view>

    <view v-if="rulesVisible" class="rules-overlay" @tap="closeRules">
      <view class="rules-panel" @tap.stop>
        <view class="panel-head">
          <view>
            <text class="panel-kicker">抽签设置</text>
            <text class="panel-title">选一个盲盒范围</text>
          </view>
          <button class="close-btn" @tap="closeRules">×</button>
        </view>

        <view class="mode-list">
          <view v-for="item in modes" :key="item.value" :class="['mode-option', mode === item.value ? 'active' : '']" @tap="mode = item.value">
            <text class="mode-title">{{ item.label }}</text>
            <text class="mode-desc">{{ item.desc }}</text>
          </view>
        </view>

        <view v-if="mode === 'CONDITION'" class="condition-card">
          <view class="condition-row">
            <text>预算上限</text>
            <view class="stepper">
              <text @tap="changeMaxPrice(-2)">-</text>
              <text>¥{{ condition.maxPrice }}</text>
              <text @tap="changeMaxPrice(2)">+</text>
            </view>
          </view>
          <view class="condition-row">
            <text>最低评分</text>
            <view class="stepper">
              <text @tap="changeMinScore(-0.5)">-</text>
              <text>{{ condition.minScore }}</text>
              <text @tap="changeMinScore(0.5)">+</text>
            </view>
          </view>
        </view>

        <view class="rules-help">
          <text>想了解抽签规则？</text>
          <button class="rules-help-btn" @tap="goRulesDetail">?</button>
        </view>
      </view>
    </view>

    <view v-if="resultVisible && result" class="result-overlay" @tap="closeResult">
      <view class="result-modal result-reveal" @tap.stop>
        <view class="result-head">
          <view>
            <text class="result-label">盲盒揭晓</text>
            <text class="result-caption">今天可以吃</text>
          </view>
          <button class="close-btn" @tap="closeResult">×</button>
        </view>

        <scroll-view scroll-y class="result-scroll">
          <view class="food-art result-art" @tap="goResultDetail">
            <image v-if="resultImage(result)" :src="resultImage(result)" mode="aspectFill" />
            <text v-else>{{ shortName(result.title) }}</text>
          </view>
          <view class="result-info">
            <text class="result-title" @tap="goResultDetail">{{ result.title }}</text>
            <text class="result-place">{{ result.canteenName }} · {{ result.merchantName }}</text>
            <text class="result-reason">{{ result.recommendReason }}</text>
            <view class="tag-row">
              <text v-for="tag in result.tags" :key="tag" class="tag">{{ tag }}</text>
            </view>
            <view class="result-meta">
              <text>¥{{ result.price }}</text>
              <text>{{ result.score }} 分</text>
            </view>
          </view>
        </scroll-view>

        <view class="action-row">
          <button class="ghost-btn" @tap="skip">再抽一次</button>
          <button class="ghost-btn" @tap="favorite">{{ resultFavorite.isFavorite ? '取消收藏' : '收藏' }}</button>
          <button v-if="result.sourceType !== 'POST'" class="ghost-btn" @tap="claimCoupon">{{ couponState.claimed ? '券已领取' : '领优惠券' }}</button>
          <button class="primary-btn" @tap="accept">{{ result.sourceType === 'POST' ? '查看分享' : '就吃它' }}</button>
          <button v-if="result.sourceType !== 'POST'" class="primary-btn" @tap="goOrder">立即下单</button>
        </view>
      </view>
    </view>

  </view>
</template>

<script>
import { checkFavorite, claimLotteryCoupon, createEatList, createFavorite, deleteFavorite, drawLottery, fetchFavorites, fetchLotteryRecords, recordLotteryAction } from '../../services/student.js'
import { assetUrl, hasToken } from '../../utils/request.js'

export default {
  data() {
    return {
      mode: 'RANDOM',
      rulesVisible: false,
      resultVisible: false,
      revealActive: false,
      revealCardVisible: false,
      revealDetailDelay: 1780,
      revealTimer: null,
      spinning: false,
      result: null,
      resultFavorite: {
        isFavorite: false,
        id: null
      },
      couponState: {
        claimed: false,
        coupon: null
      },
      history: [],
      condition: {
        maxPrice: 20,
        minScore: 4
      },
      modes: [
        { label: '随缘抽', value: 'RANDOM', desc: '全平台随机' },
        { label: '条件抽', value: 'CONDITION', desc: '预算评分筛选' },
        { label: '收藏抽', value: 'FAVORITE', desc: '只从收藏里抽' }
      ]
    }
  },
  onShow() {
    this.loadHistory()
  },
  methods: {
    requireLogin() {
      if (hasToken()) return true
      uni.showToast({ title: '请先在我的页面登录', icon: 'none' })
      setTimeout(() => {
        uni.switchTab({ url: '/pages/mine/index' })
      }, 500)
      return false
    },
    async loadHistory() {
      if (!hasToken()) {
        this.history = []
        return
      }
      try {
        const page = await fetchLotteryRecords()
        this.history = page.records || []
      } catch (error) {
        this.history = []
      }
    },
    async draw() {
      if (this.spinning) return
      if (!this.requireLogin()) return
      this.spinning = true
      this.resultFavorite = { isFavorite: false, id: null }
      this.couponState = { claimed: false, coupon: null }
      const condition = this.mode === 'CONDITION' ? this.condition : {}
      try {
        const result = await drawLottery(this.mode, condition)
        this.startReveal(result)
      } catch (error) {
        this.stopReveal()
        this.spinning = false
        uni.showToast({ title: error.message || '抽签失败', icon: 'none' })
      }
    },
    changeMaxPrice(delta) {
      this.condition.maxPrice = Math.max(8, this.condition.maxPrice + delta)
    },
    changeMinScore(delta) {
      this.condition.minScore = Math.min(5, Math.max(3, this.condition.minScore + delta))
    },
    openRules() {
      this.rulesVisible = true
    },
    closeRules() {
      this.rulesVisible = false
    },
    goRulesDetail() {
      this.closeRules()
      uni.navigateTo({ url: '/pages/lottery-rules/index' })
    },
    goCouponDraw() {
      uni.navigateTo({ url: '/pages/coupon-draw/index' })
    },
    closeResult() {
      this.stopReveal()
      this.resultVisible = false
    },
    startReveal(result) {
      this.result = result
      this.resultVisible = false
      this.revealActive = true
      this.revealCardVisible = true
      this.clearRevealTimer()
      this.revealTimer = setTimeout(() => {
        this.finishReveal()
      }, this.revealDetailDelay)
    },
    finishReveal() {
      this.resultVisible = true
      this.revealActive = false
      this.revealCardVisible = false
      this.loadResultFavorite()
      this.spinning = false
      this.clearRevealTimer()
    },
    stopReveal() {
      this.revealActive = false
      this.revealCardVisible = false
      this.clearRevealTimer()
    },
    clearRevealTimer() {
      if (!this.revealTimer) return
      clearTimeout(this.revealTimer)
      this.revealTimer = null
    },
    shortName(name) {
      return name ? name.slice(0, 2) : '饭'
    },
    resultImage(result) {
      const image = result && result.images && result.images.length ? result.images[0] : result.coverImageUrl
      return assetUrl(image)
    },
    async skip() {
      if (!this.requireLogin()) return
      try {
        if (this.result) await recordLotteryAction(this.result.recordId, 'SKIP')
        this.draw()
      } catch (error) {
        uni.showToast({ title: error.message || '操作失败', icon: 'none' })
      }
    },
    async favorite() {
      if (!this.requireLogin()) return
      try {
        if (this.resultFavorite.isFavorite) {
          if (!this.resultFavorite.id) {
            await this.loadResultFavorite()
          }
          if (!this.resultFavorite.id) {
            uni.showToast({ title: '未找到收藏记录', icon: 'none' })
            return
          }
          await deleteFavorite(this.resultFavorite.id)
          this.resultFavorite = { isFavorite: false, id: null }
          uni.showToast({ title: '已取消收藏', icon: 'success' })
          return
        }
        const data = await createFavorite(this.result.sourceId, this.targetType(this.result))
        this.resultFavorite = { isFavorite: true, id: data.id }
        if (this.result.recordId) {
          await recordLotteryAction(this.result.recordId, 'FAVORITE')
        }
        uni.showToast({ title: '已收藏', icon: 'success' })
      } catch (error) {
        uni.showToast({ title: error.message || '操作失败', icon: 'none' })
      }
    },
    async loadResultFavorite() {
      if (!this.result || !this.result.sourceId || !hasToken()) {
        this.resultFavorite = { isFavorite: false, id: null }
        return
      }
      try {
        const targetType = this.targetType(this.result)
        const state = await checkFavorite(this.result.sourceId, targetType)
        let favoriteId = state.favoriteId || null
        if (state.isFavorite && !favoriteId) {
          const page = await fetchFavorites({ targetType, size: 50 })
          const matched = (page.records || []).find((item) => String(item.targetId) === String(this.result.sourceId))
          favoriteId = matched ? matched.id : null
        }
        this.resultFavorite = { isFavorite: !!state.isFavorite, id: favoriteId }
      } catch (error) {
        this.resultFavorite = { isFavorite: false, id: null }
      }
    },
    async accept() {
      if (!this.requireLogin()) return
      try {
        if (this.result.sourceType === 'POST') {
          await recordLotteryAction(this.result.recordId, 'ACCEPT')
          this.goResultDetail()
          return
        }
        await createEatList(this.result.sourceId, this.result.recordId)
        await recordLotteryAction(this.result.recordId, 'ACCEPT')
        uni.showToast({ title: '已加入想吃', icon: 'success' })
        this.loadHistory()
      } catch (error) {
        uni.showToast({ title: error.message || '操作失败', icon: 'none' })
      }
    },
    async claimCoupon() {
      if (!this.requireLogin() || !this.result || this.result.sourceType === 'POST') return
      try {
        const coupon = await claimLotteryCoupon(this.result.recordId)
        this.couponState = { claimed: true, coupon }
        uni.showToast({ title: '优惠券已领取', icon: 'success' })
      } catch (error) {
        uni.showToast({ title: error.message || '领券失败', icon: 'none' })
      }
    },
    goOrder() {
      if (!this.requireLogin() || !this.result) return
      const couponId = this.couponState.coupon && this.couponState.coupon.id ? this.couponState.coupon.id : ''
      uni.navigateTo({
        url: `/pages/order-confirm/index?dishId=${this.result.sourceId}&recordId=${this.result.recordId}&couponId=${couponId}`
      })
    },
    targetType(item) {
      return item && item.sourceType === 'POST' ? 'POST' : 'DISH'
    },
    goResultDetail() {
      if (!this.result) return
      this.goDetail(this.result.sourceId, this.result.sourceType)
    },
    goDetail(id, sourceType = 'DISH') {
      if (!id) return
      if (sourceType === 'POST') {
        uni.navigateTo({ url: `/pages/post-detail/index?id=${id}` })
        return
      }
      uni.navigateTo({ url: `/pages/dish-detail/index?id=${id}` })
    },
    actionText(action) {
      const map = { ACCEPT: '就吃它', FAVORITE: '已收藏', SKIP: '跳过' }
      return map[action] || '看过'
    }
  }
}
</script>

<style>
.lottery-page {
  position: relative;
  min-height: 100vh;
  padding-top: calc(var(--status-bar-height) + 112rpx);
  padding-bottom: 160rpx;
  overflow: hidden;
  background:
    linear-gradient(180deg, #fff1e8 0%, #fff8f2 60%, #fffaf6 100%);
}

.lottery-titlebar,
.panel-head,
.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.lottery-titlebar {
  position: relative;
  z-index: 2;
  min-height: 92rpx;
}

.title-copy {
  flex: 1;
  min-width: 0;
  padding-left: 92rpx;
  text-align: center;
}

.page-title {
  display: block;
  color: #241811;
  font-size: 34rpx;
  font-weight: 900;
  line-height: 1.18;
}

.page-subtitle {
  display: block;
  margin-top: 5rpx;
  color: #8a6c5b;
  font-size: 21rpx;
  font-weight: 700;
  line-height: 1.3;
}

.rules-btn {
  flex: 0 0 76rpx;
  width: 76rpx;
  height: 46rpx;
  border-radius: 999rpx;
  background: #f7e5da;
  color: #5d4030;
  font-size: 20rpx;
  font-weight: 900;
  border: 2rpx solid rgba(140, 114, 99, 0.14);
  box-shadow: 0 8rpx 18rpx rgba(153, 71, 0, 0.08);
}

.blindbox-stage {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: calc(100vh - 306rpx);
  padding: 22rpx 0 80rpx;
}

.draw-box {
  position: relative;
  width: 466rpx;
  padding-top: 34rpx;
  animation: box-float 4.2s ease-in-out infinite;
}

.draw-box.spinning {
  animation: box-shake 0.52s ease-in-out;
}

.draw-box.revealing {
  animation: box-reveal 1.08s cubic-bezier(0.2, 0.8, 0.24, 1);
}

.draw-box.revealing .box-gift {
  animation: gift-lift 0.88s cubic-bezier(0.18, 0.9, 0.26, 1);
}

.box-word {
  position: absolute;
  left: 56rpx;
  top: 2rpx;
  z-index: 2;
  color: #ff7619;
  font-size: 30rpx;
  font-weight: 500;
  line-height: 1;
  transform: rotate(8deg);
}

.box-shell {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 456rpx;
  height: 456rpx;
  border-radius: 76rpx;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.84), rgba(255, 237, 226, 0.94)),
    #f9dfd1;
  border: 10rpx solid rgba(255, 255, 255, 0.94);
  box-shadow:
    0 34rpx 72rpx rgba(153, 71, 0, 0.16),
    inset 0 -14rpx 26rpx rgba(235, 170, 137, 0.14);
}

.box-gift {
  position: relative;
  width: 150rpx;
  height: 140rpx;
  transform: translateY(12rpx);
}

.gift-loop {
  position: absolute;
  top: -4rpx;
  width: 56rpx;
  height: 46rpx;
  border: 12rpx solid #ff7200;
  border-radius: 42rpx 42rpx 6rpx 42rpx;
  background: transparent;
}

.gift-loop.left {
  left: 22rpx;
  transform: rotate(25deg);
}

.gift-loop.right {
  right: 22rpx;
  border-radius: 42rpx 42rpx 42rpx 6rpx;
  transform: rotate(-25deg);
}

.gift-lid {
  position: absolute;
  left: 16rpx;
  top: 46rpx;
  width: 118rpx;
  height: 24rpx;
  border: 12rpx solid #ff7200;
  border-bottom-width: 10rpx;
  border-radius: 10rpx 10rpx 0 0;
  background: #fff0e8;
}

.gift-body {
  position: absolute;
  left: 22rpx;
  top: 76rpx;
  width: 106rpx;
  height: 74rpx;
  border: 12rpx solid #ff7200;
  border-top: 0;
  border-radius: 0 0 12rpx 12rpx;
  background: rgba(255, 240, 232, 0.62);
}

.gift-ribbon {
  position: absolute;
  left: 69rpx;
  top: 54rpx;
  width: 12rpx;
  height: 92rpx;
  border-radius: 999rpx;
  background: #ff7200;
}

.open-box-btn {
  width: 406rpx;
  height: 104rpx;
  margin-top: 84rpx;
  border-radius: 36rpx;
  background: linear-gradient(135deg, #ff7200, #ff8600);
  color: #fffdf7;
  font-size: 30rpx;
  font-weight: 900;
  box-shadow: 0 22rpx 42rpx rgba(255, 114, 0, 0.28);
}

.open-box-btn.disabled {
  opacity: 0.82;
  transform: scale(0.98);
}

.coupon-float-entry {
  position: fixed;
  right: 22rpx;
  bottom: 188rpx;
  z-index: 12;
  width: 176rpx;
  padding: 20rpx 18rpx;
  overflow: hidden;
  border: 4rpx solid rgba(255, 255, 255, 0.88);
  border-radius: 30rpx;
  background:
    linear-gradient(135deg, rgba(255, 250, 225, 0.98), rgba(255, 206, 128, 0.98)),
    #ffd64e;
  box-shadow: 0 18rpx 34rpx rgba(148, 70, 16, 0.2);
  transform-origin: 72% 88%;
  transition: transform 0.24s ease, box-shadow 0.24s ease;
  animation: coupon-entry-drift 3.8s ease-in-out infinite;
}

.coupon-float-entry::after {
  content: "";
  position: absolute;
  inset: 8rpx;
  border-radius: 24rpx;
  border: 2rpx solid rgba(255, 255, 255, 0.22);
  box-shadow: inset 0 0 24rpx rgba(255, 253, 224, 0.42);
  pointer-events: none;
  animation: coupon-entry-glow 3.8s ease-in-out infinite;
}

.coupon-float-entry:active {
  box-shadow: 0 10rpx 22rpx rgba(148, 70, 16, 0.18);
  transform: translateY(2rpx) scale(0.97);
}

.coupon-float-kicker,
.coupon-float-title {
  display: block;
}

.coupon-float-kicker {
  color: #a85818;
  font-size: 20rpx;
  font-weight: 900;
}

.coupon-float-title {
  margin-top: 5rpx;
  color: #241811;
  font-size: 28rpx;
  font-weight: 900;
}

.spark {
  position: absolute;
  z-index: 1;
  width: 18rpx;
  height: 18rpx;
  border: 3rpx solid currentColor;
  transform: rotate(45deg);
}

.spark::before,
.spark::after {
  content: "";
  position: absolute;
  left: 50%;
  top: 50%;
  background: currentColor;
  transform: translate(-50%, -50%);
}

.spark::before {
  width: 3rpx;
  height: 30rpx;
}

.spark::after {
  width: 30rpx;
  height: 3rpx;
}

.spark-left {
  left: 72rpx;
  top: 268rpx;
  color: #ff8a2b;
}

.spark-right {
  right: 76rpx;
  top: 396rpx;
  color: #ff9f43;
  transform: scale(0.72) rotate(45deg);
}

.spark-bottom {
  right: 92rpx;
  bottom: 100rpx;
  color: #00a8ff;
  transform: scale(0.58) rotate(45deg);
}

.mascot-dot {
  position: absolute;
  left: 2rpx;
  top: 150rpx;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 82rpx;
  height: 82rpx;
  overflow: hidden;
  border-radius: 50%;
  background:
    linear-gradient(145deg, #9d6348 0%, #d58e62 56%, #f9d7bb 100%);
  border: 4rpx solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 12rpx 24rpx rgba(93, 64, 48, 0.18);
}

.mascot-face {
  display: flex;
  gap: 14rpx;
}

.mascot-eye {
  width: 8rpx;
  height: 8rpx;
  border-radius: 50%;
  background: #3e2519;
}

.mascot-smile {
  width: 24rpx;
  height: 12rpx;
  margin-top: 7rpx;
  border-bottom: 4rpx solid #3e2519;
  border-radius: 0 0 18rpx 18rpx;
}

.reveal-glow {
  position: absolute;
  left: 50%;
  top: calc(50% - 128rpx);
  z-index: 2;
  width: 520rpx;
  height: 520rpx;
  pointer-events: none;
  transform: translate(-50%, -50%);
}

.reveal-ring {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 310rpx;
  height: 310rpx;
  border-radius: 50%;
  background:
    radial-gradient(circle, rgba(255, 242, 207, 0.9) 0%, rgba(255, 196, 120, 0.34) 48%, rgba(255, 196, 120, 0) 72%);
  transform: translate(-50%, -50%);
  animation: reveal-bloom 0.62s ease-out forwards;
}

.reveal-star {
  position: absolute;
  width: 18rpx;
  height: 18rpx;
  color: #ff8a2b;
  opacity: 0;
  transform: rotate(45deg);
  animation: reveal-star 0.56s ease-out forwards;
}

.reveal-star::before,
.reveal-star::after {
  content: "";
  position: absolute;
  left: 50%;
  top: 50%;
  border-radius: 999rpx;
  background: currentColor;
  transform: translate(-50%, -50%);
}

.reveal-star::before {
  width: 4rpx;
  height: 34rpx;
}

.reveal-star::after {
  width: 34rpx;
  height: 4rpx;
}

.reveal-star-one {
  left: 84rpx;
  top: 152rpx;
}

.reveal-star-two {
  right: 92rpx;
  top: 184rpx;
  color: #ffb449;
  animation-delay: 0.06s;
}

.reveal-star-three {
  right: 130rpx;
  bottom: 128rpx;
  color: #00a8ff;
  animation-delay: 0.1s;
}

.reveal-card {
  position: absolute;
  left: 50%;
  top: calc(50% - 128rpx);
  z-index: 3;
  display: flex;
  align-items: center;
  width: 352rpx;
  min-height: 146rpx;
  padding: 16rpx;
  border: 4rpx solid rgba(255, 255, 255, 0.92);
  border-radius: 36rpx;
  background: rgba(255, 247, 239, 0.98);
  box-shadow:
    0 28rpx 58rpx rgba(124, 63, 29, 0.2),
    inset 0 2rpx 0 rgba(255, 255, 255, 0.72);
  pointer-events: none;
  transform-origin: center bottom;
  animation:
    reveal-card-rise 0.96s cubic-bezier(0.18, 0.88, 0.24, 1) forwards,
    reveal-card-pause 0.82s 0.96s ease-out forwards;
}

.reveal-card-art {
  position: relative;
  display: flex;
  flex: 0 0 108rpx;
  align-items: center;
  justify-content: center;
  width: 108rpx;
  height: 108rpx;
  overflow: hidden;
  border-radius: 28rpx;
  background:
    linear-gradient(135deg, rgba(255, 138, 43, 0.2), rgba(255, 240, 214, 0.82)),
    #ffdcc5;
  color: #ff7200;
  font-size: 34rpx;
  font-weight: 900;
}

.reveal-card-art image {
  width: 100%;
  height: 100%;
}

.reveal-card-copy {
  min-width: 0;
  margin-left: 18rpx;
}

.reveal-card-label,
.reveal-card-title {
  display: block;
}

.reveal-card-label {
  color: #ff7200;
  font-size: 20rpx;
  font-weight: 900;
}

.reveal-card-title {
  max-width: 186rpx;
  margin-top: 6rpx;
  overflow: hidden;
  color: #241811;
  font-size: 28rpx;
  font-weight: 900;
  line-height: 1.22;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rules-overlay,
.result-overlay {
  position: fixed;
  left: 0;
  top: 0;
  z-index: 20;
  display: flex;
  justify-content: center;
  width: 100%;
  height: 100%;
  padding: calc(var(--status-bar-height) + 122rpx) 28rpx 42rpx;
  background: rgba(72, 39, 22, 0.18);
}

.rules-overlay {
  align-items: flex-start;
}

.rules-panel,
.result-modal {
  width: 100%;
  border: 2rpx solid rgba(140, 114, 99, 0.14);
  background: rgba(255, 250, 246, 0.98);
  box-shadow: 0 30rpx 72rpx rgba(73, 43, 28, 0.18);
}

.rules-panel {
  max-width: 680rpx;
  padding: 30rpx;
  border-radius: 42rpx;
}

.panel-kicker,
.result-label {
  display: block;
  color: #ff7200;
  font-size: 21rpx;
  font-weight: 900;
}

.panel-title {
  display: block;
  margin-top: 8rpx;
  color: #241811;
  font-size: 34rpx;
  font-weight: 900;
}

.close-btn {
  flex: 0 0 58rpx;
  width: 58rpx;
  height: 58rpx;
  border-radius: 50%;
  background: #f7e8df;
  color: #7b6046;
  font-size: 34rpx;
  font-weight: 700;
  line-height: 1;
}

.mode-list {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
  margin-top: 28rpx;
}

.mode-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 90rpx;
  padding: 0 24rpx;
  border-radius: 28rpx;
  background: #fff3ea;
  border: 2rpx solid rgba(43, 33, 24, 0.06);
}

.mode-option.active {
  background: linear-gradient(135deg, #ffeadb, #fff6ef);
  border-color: rgba(255, 114, 0, 0.26);
  box-shadow: inset 0 0 0 2rpx rgba(255, 114, 0, 0.06);
}

.mode-title {
  color: #241811;
  font-size: 27rpx;
  font-weight: 900;
}

.mode-desc {
  color: #8a7a68;
  font-size: 22rpx;
  font-weight: 800;
}

.condition-card {
  margin-top: 18rpx;
  padding: 18rpx 22rpx;
  border-radius: 28rpx;
  background: #fff7f1;
  border: 2rpx solid rgba(43, 33, 24, 0.06);
}

.condition-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 70rpx;
  color: #5d4a3b;
  font-size: 26rpx;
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
  min-width: 70rpx;
  text-align: center;
  color: #e94b35;
  font-size: 27rpx;
  font-weight: 900;
}

.rules-help {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12rpx;
  min-height: 62rpx;
  margin-top: 18rpx;
  color: #8a6c5b;
  font-size: 22rpx;
  font-weight: 800;
}

.rules-help-btn {
  width: 54rpx;
  height: 54rpx;
  border-radius: 50%;
  background: #ff7200;
  color: #fffdf7;
  font-size: 28rpx;
  font-weight: 900;
  box-shadow: 0 12rpx 22rpx rgba(255, 114, 0, 0.22);
}

.result-overlay {
  z-index: 30;
  align-items: center;
  padding-top: calc(var(--status-bar-height) + 38rpx);
  animation: overlay-in 0.24s ease-out;
}

.result-modal {
  display: flex;
  flex-direction: column;
  max-width: 690rpx;
  max-height: calc(100vh - 96rpx);
  padding: 28rpx;
  border-radius: 44rpx;
}

.result-reveal {
  animation: result-settle 0.46s cubic-bezier(0.18, 0.88, 0.28, 1.08);
  transform-origin: center 70%;
}

.result-caption {
  display: block;
  margin-top: 8rpx;
  color: #241811;
  font-size: 34rpx;
  font-weight: 900;
}

.result-scroll {
  flex: 1;
  min-height: 0;
  max-height: 790rpx;
  margin-top: 22rpx;
}

.result-art {
  display: flex;
  align-items: flex-end;
  height: 278rpx;
  padding: 28rpx;
  color: #fffdf7;
  font-size: 58rpx;
  font-weight: 900;
}

.result-art image {
  position: absolute;
  left: 0;
  top: 0;
  z-index: 0;
  width: 100%;
  height: 100%;
}

.result-art text {
  position: relative;
  z-index: 1;
}

.result-info {
  padding: 22rpx 4rpx 8rpx;
}

.result-title {
  display: block;
  margin-top: 6rpx;
  color: #241811;
  font-size: 40rpx;
  font-weight: 900;
}

.result-place,
.result-reason {
  display: block;
  margin-top: 10rpx;
  color: #6f5e4e;
  font-size: 25rpx;
  line-height: 1.42;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-top: 18rpx;
}

.tag {
  padding: 8rpx 14rpx;
  border-radius: 999rpx;
  background: #e9f8cf;
  color: #4f8f20;
  font-size: 21rpx;
  font-weight: 800;
}

.result-meta {
  display: flex;
  justify-content: space-between;
  margin-top: 20rpx;
  color: #e94b35;
  font-size: 30rpx;
  font-weight: 900;
}

.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
  margin-top: 20rpx;
}

.action-row button {
  flex: 1 0 calc(50% - 8rpx);
  min-height: 72rpx;
}

.action-row .primary-btn {
  flex-basis: 100%;
}

@keyframes box-float {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-14rpx);
  }
}

@keyframes coupon-entry-drift {
  0%,
  100% {
    transform: translateY(0) rotate(0deg);
  }
  38% {
    transform: translateY(-8rpx) rotate(-1deg);
  }
  72% {
    transform: translateY(-3rpx) rotate(0.6deg);
  }
}

@keyframes coupon-entry-glow {
  0%,
  100% {
    opacity: 0.34;
  }
  48% {
    opacity: 0.88;
  }
}

@keyframes box-shake {
  0% {
    transform: scale(1) rotate(0);
  }
  34% {
    transform: scale(0.94) rotate(3deg);
  }
  70% {
    transform: scale(1.03) rotate(-2deg);
  }
  100% {
    transform: scale(1) rotate(0);
  }
}

@keyframes box-reveal {
  0% {
    transform: translateY(0) scale(1);
  }
  18% {
    transform: translateY(8rpx) scale(0.97);
  }
  42% {
    transform: translateY(-4rpx) scale(1.02) rotate(2deg);
  }
  68% {
    transform: translateY(-10rpx) scale(1.035) rotate(-1.5deg);
  }
  100% {
    transform: translateY(0) scale(1);
  }
}

@keyframes gift-lift {
  0% {
    transform: translateY(12rpx) scale(1);
  }
  45% {
    transform: translateY(-10rpx) scale(1.04);
  }
  100% {
    transform: translateY(12rpx) scale(1);
  }
}

@keyframes reveal-bloom {
  0% {
    opacity: 0;
    transform: translate(-50%, -50%) scale(0.56);
  }
  34% {
    opacity: 0.96;
  }
  100% {
    opacity: 0;
    transform: translate(-50%, -50%) scale(1.36);
  }
}

@keyframes reveal-star {
  0% {
    opacity: 0;
    transform: scale(0.48) rotate(45deg);
  }
  30% {
    opacity: 0.9;
  }
  100% {
    opacity: 0;
    transform: scale(1.24) translateY(-16rpx) rotate(45deg);
  }
}

@keyframes reveal-card-rise {
  0% {
    opacity: 0;
    transform: translate(-50%, 96rpx) scale(0.24) rotate(-7deg);
  }
  18% {
    opacity: 1;
  }
  64% {
    opacity: 1;
    transform: translate(-50%, -116rpx) scale(0.94) rotate(2deg);
  }
  100% {
    opacity: 1;
    transform: translate(-50%, -156rpx) scale(1) rotate(-1deg);
  }
}

@keyframes reveal-card-pause {
  0% {
    opacity: 1;
    transform: translate(-50%, -156rpx) scale(1) rotate(-1deg);
  }
  56% {
    opacity: 1;
    transform: translate(-50%, -156rpx) scale(1.01) rotate(0);
  }
  100% {
    opacity: 0;
    transform: translate(-50%, -174rpx) scale(1.035) rotate(0);
  }
}

@keyframes overlay-in {
  from {
    background: rgba(72, 39, 22, 0);
  }
  to {
    background: rgba(72, 39, 22, 0.18);
  }
}

@keyframes result-settle {
  0% {
    opacity: 0;
    transform: translateY(42rpx) scale(0.9);
  }
  72% {
    opacity: 1;
    transform: translateY(-6rpx) scale(1.015);
  }
  100% {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}
</style>
