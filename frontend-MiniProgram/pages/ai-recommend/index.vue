<template>
  <view class="page ai-page">
    <view class="nav">
      <view class="back-btn" @tap="goBack">
        <view class="back-icon"></view>
      </view>
      <view class="nav-copy">
        <text class="nav-kicker">EatNow</text>
        <text class="nav-title">AI 点餐</text>
      </view>
      <view class="status-dot" :class="{ muted: moduleUnavailable }"></view>
    </view>

    <view class="hero">
      <view class="hero-copy">
        <text class="hero-title">先聊口味，再落到这顿饭</text>
        <text class="hero-sub">它会结合你的偏好和当前条件，给出更贴近这一餐的建议。</text>
      </view>
      <view class="hero-art">
        <view class="plate"></view>
        <view class="steam steam-a"></view>
        <view class="steam steam-b"></view>
        <view class="steam steam-c"></view>
      </view>
    </view>

    <view class="chips">
      <view v-for="item in quickPrompts" :key="item" class="chip" @tap="sendPreset(item)">
        <text>{{ item }}</text>
      </view>
    </view>

    <scroll-view
      class="chat"
      scroll-y
      :scroll-into-view="scrollIntoView"
      scroll-with-animation
      show-scrollbar="false"
    >
      <view
        v-for="(message, index) in messages"
        :id="`msg-${index}`"
        :key="message.id"
        class="message-row"
        :class="message.role"
      >
        <view class="bubble">
          <text class="bubble-text">{{ message.content }}</text>
        </view>

        <view v-if="message.recallMeta" class="recall-meta">
          <text>{{ message.recallMeta }}</text>
        </view>

        <view v-if="message.recommendations && message.recommendations.length" class="recommend-list">
          <view
            v-for="dish in message.recommendations"
            :key="dish.dishId"
            class="recommend-card"
            @tap="goDish(dish.dishId)"
          >
            <view class="dish-cover">
              <image v-if="dishImage(dish)" :src="dishImage(dish)" mode="aspectFill" />
              <text v-else>{{ shortName(dish.name) }}</text>
            </view>
            <view class="dish-info">
              <view class="dish-head">
                <text class="dish-name">{{ dish.name }}</text>
                <text class="dish-price">¥{{ price(dish.price) }}</text>
              </view>
              <text class="dish-place">{{ dish.canteenName || '校内' }} · {{ dish.stallName || dish.merchantName || '窗口' }}</text>
              <text class="dish-reason">{{ dish.recommendReason || '综合你的偏好和当前条件推荐。' }}</text>
              <view class="dish-actions">
                <text class="dish-score">{{ dish.score || '4.5' }} 分</text>
                <button v-if="!isMerchant" class="want-btn" @tap.stop="goOrder(dish)">下单</button>
              </view>
            </view>
          </view>
        </view>
      </view>

      <view v-if="sending" id="msg-loading" class="message-row assistant">
        <view class="bubble loading-bubble">
          <view class="typing-dot"></view>
          <view class="typing-dot"></view>
          <view class="typing-dot"></view>
        </view>
      </view>
    </scroll-view>

    <view v-if="moduleUnavailable" class="notice">
      <text>智能推荐暂时没有连上，其他功能照常可用。</text>
    </view>

    <view class="composer">
      <input
        v-model="draft"
        class="composer-input"
        confirm-type="send"
        placeholder="比如：想吃清淡点，预算 15"
        :disabled="sending"
        @confirm="sendDraft"
      />
      <button class="send-btn" :class="{ disabled: sending || !draft.trim() }" @tap="sendDraft">
        <text>发送</text>
      </button>
    </view>
  </view>
</template>

<script>
import { chatWithLlmRecommendation } from '../../services/student.js'
import { assetUrl, hasToken } from '../../utils/request.js'

const CONVERSATION_KEY = 'eatnow_ai_conversation_id'
const MESSAGES_KEY = 'eatnow_ai_messages'

export default {
  data() {
    return {
      role: '',
      conversationId: '',
      draft: '',
      sending: false,
      moduleUnavailable: false,
      scrollIntoView: '',
      messages: [
        {
          id: 'welcome',
          role: 'assistant',
          content: '今天想吃什么方向？你可以先说口味、预算、食堂，准备好了再让我推荐。'
        }
      ],
      quickPrompts: ['清淡一点', '15 元以内', '想吃辣的', '可以了，帮我推荐']
    }
  },
  onLoad() {
    this.role = uni.getStorageSync('eatnow_role') || 'STUDENT'
    this.conversationId = uni.getStorageSync(this.conversationKey()) || ''
    this.restoreSessionMessages()
  },
  computed: {
    isMerchant() {
      return this.role === 'MERCHANT'
    }
  },
  methods: {
    goBack() {
      uni.navigateBack({
        fail: () => uni.switchTab({ url: '/pages/index/index' })
      })
    },
    requireLogin() {
      if (hasToken()) {
        return true
      }
      uni.showToast({ title: '请先登录再使用 AI 点餐', icon: 'none' })
      setTimeout(() => {
        uni.switchTab({ url: '/pages/mine/index' })
      }, 600)
      return false
    },
    sendPreset(text) {
      if (this.sending) return
      this.sendMessage(text)
    },
    sendDraft() {
      if (this.sending) return
      const text = this.draft.trim()
      if (!text) return
      this.sendMessage(text)
    },
    async sendMessage(text) {
      if (!this.requireLogin()) return
      const content = text.trim()
      if (!content) return
      this.draft = ''
      this.addMessage({ role: 'user', content })
      this.sending = true
      this.moduleUnavailable = false
      this.scrollLoading()
      try {
        const data = await this.sendChatRequest({
          conversationId: this.conversationId || undefined,
          message: content,
          limit: 3
        })
        this.conversationId = data.conversationId || this.conversationId
        if (this.conversationId) {
          uni.setStorageSync(this.conversationKey(), this.conversationId)
        }
        this.addMessage({
          role: 'assistant',
          content: data.reply || '我再确认一下你的口味和预算。',
          action: data.action || 'ASK',
          recommendations: data.recommendations || [],
          recallMeta: this.buildRecallMeta(data)
        })
      } catch (error) {
        this.moduleUnavailable = true
        this.addMessage({
          role: 'assistant',
          content: this.errorText(error)
        })
      } finally {
        this.sending = false
        this.scrollToBottom()
      }
    },
    addMessage(message) {
      this.messages.push({
        id: `${Date.now()}-${this.messages.length}`,
        recommendations: [],
        recallMeta: '',
        ...message
      })
      this.saveSessionMessages()
      this.$nextTick(this.scrollToBottom)
    },
    conversationKey() {
      return `${CONVERSATION_KEY}_${this.role || 'STUDENT'}`
    },
    messagesKey() {
      return `${MESSAGES_KEY}_${this.role || 'STUDENT'}`
    },
    sessionMessageStore() {
      if (typeof getApp !== 'function') {
        return null
      }
      const globalData = getApp().globalData || (getApp().globalData = {})
      if (!globalData[MESSAGES_KEY]) {
        globalData[MESSAGES_KEY] = {}
      }
      return globalData[MESSAGES_KEY]
    },
    restoreSessionMessages() {
      const store = this.sessionMessageStore()
      const session = store && store[this.messagesKey()]
      if (!session || !Array.isArray(session.messages) || !session.messages.length) {
        return
      }
      this.messages = session.messages
      this.conversationId = session.conversationId || this.conversationId
      this.$nextTick(this.scrollToBottom)
    },
    saveSessionMessages() {
      const store = this.sessionMessageStore()
      if (!store) {
        return
      }
      store[this.messagesKey()] = {
        conversationId: this.conversationId,
        messages: this.messages
      }
    },
    sendChatRequest(payload) {
      return chatWithLlmRecommendation(payload)
    },
    buildRecallMeta(data) {
      if (!data) {
        return ''
      }
      if (data.vectorFallbackUsed) {
        return data.vectorFallbackReason ? `语义搜索回退：${data.vectorFallbackReason}` : '语义搜索回退'
      }
      if (data.vectorRecallUsed === true) {
        return '语义搜索结果'
      }
      return '简单筛选结果'
    },
    scrollToBottom() {
      this.scrollIntoView = `msg-${Math.max(this.messages.length - 1, 0)}`
    },
    scrollLoading() {
      this.$nextTick(() => {
        this.scrollIntoView = 'msg-loading'
      })
    },
    errorText(error) {
      const message = error && error.message ? error.message : ''
      if (message.includes('503') || message.includes('disabled')) {
        return '智能推荐现在还没开启。你可以先去抽签或菜品页看看。'
      }
      if (message.includes('401')) {
        return '登录状态过期了，先去我的页面重新登录一下。'
      }
      return '这次没有连上智能推荐，稍后再试。'
    },
    dishImage(dish) {
      const image = dish && dish.images && dish.images.length ? dish.images[0] : ''
      return assetUrl(image)
    },
    shortName(name = '') {
      return name ? name.slice(0, 2) : '饭'
    },
    price(value) {
      if (value === undefined || value === null || value === '') {
        return '--'
      }
      return Number(value).toFixed(0)
    },
    goDish(id) {
      if (!id) return
      uni.navigateTo({ url: `/pages/dish-detail/index?id=${id}` })
    },
    goOrder(dish) {
      if (!this.requireLogin() || !dish || !dish.dishId) return
      uni.navigateTo({
        url: `/pages/order-confirm/index?dishId=${dish.dishId}`
      })
    }
  }
}
</script>

<style>
.ai-page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  padding: 24rpx 28rpx 24rpx;
  background:
    radial-gradient(circle at 14% 0%, rgba(255, 214, 78, 0.26), transparent 280rpx),
    radial-gradient(circle at 84% 12%, rgba(127, 189, 65, 0.16), transparent 260rpx),
    linear-gradient(180deg, #fff7ea 0%, #fffaf2 54%, #f7fbec 100%);
}

.nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
}

.back-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60rpx;
  height: 60rpx;
  border-radius: 16rpx;
  background: #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.back-icon {
  width: 18rpx;
  height: 18rpx;
  border-left: 5rpx solid #241811;
  border-bottom: 5rpx solid #241811;
  transform: translateX(3rpx) rotate(45deg);
}

.nav-copy {
  flex: 1;
  min-width: 0;
}

.nav-kicker {
  display: block;
  color: #4f8f20;
  font-size: 20rpx;
  font-weight: 900;
  letter-spacing: 0;
}

.nav-title {
  display: block;
  margin-top: 2rpx;
  color: #241811;
  font-size: 34rpx;
  font-weight: 900;
}

.status-dot {
  width: 22rpx;
  height: 22rpx;
  border-radius: 50%;
  background: #7fbd41;
  box-shadow: 0 0 0 10rpx rgba(127, 189, 65, 0.12);
}

.status-dot.muted {
  background: #e94b35;
  box-shadow: 0 0 0 10rpx rgba(233, 75, 53, 0.12);
}

.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  min-height: 248rpx;
  margin-top: 22rpx;
  padding: 28rpx;
  overflow: hidden;
  border-radius: 24rpx;
  background:
    linear-gradient(135deg, rgba(255, 253, 247, 0.98), rgba(255, 238, 195, 0.96)),
    #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  box-shadow: 0 20rpx 38rpx rgba(93, 74, 59, 0.08);
}

.hero-copy {
  flex: 1;
  min-width: 0;
}

.hero-title {
  display: block;
  color: #241811;
  font-size: 48rpx;
  font-weight: 900;
  line-height: 1.08;
}

.hero-sub {
  display: block;
  margin-top: 14rpx;
  color: #6b5644;
  font-size: 24rpx;
  line-height: 1.45;
}

.hero-art {
  position: relative;
  flex: 0 0 182rpx;
  width: 182rpx;
  height: 182rpx;
}

.plate {
  position: absolute;
  right: 0;
  bottom: 4rpx;
  width: 156rpx;
  height: 156rpx;
  border-radius: 50%;
  background:
    radial-gradient(circle, #fffdf7 0 34rpx, #ffd64e 35rpx 68rpx, #e94b35 69rpx 78rpx, #fffdf7 79rpx);
  box-shadow: 0 18rpx 30rpx rgba(233, 75, 53, 0.16);
}

.steam {
  position: absolute;
  top: 0;
  width: 16rpx;
  border-radius: 999rpx;
  background: rgba(127, 189, 65, 0.3);
  transform: rotate(18deg);
}

.steam-a {
  right: 36rpx;
  height: 66rpx;
}

.steam-b {
  right: 80rpx;
  height: 90rpx;
  background: rgba(233, 75, 53, 0.22);
}

.steam-c {
  right: 124rpx;
  height: 56rpx;
}

.chips {
  display: flex;
  gap: 14rpx;
  margin-top: 18rpx;
  overflow-x: auto;
  white-space: nowrap;
}

.chip {
  flex: 0 0 auto;
  padding: 16rpx 22rpx;
  border-radius: 999rpx;
  background: #241811;
  color: #fffdf7;
  font-size: 24rpx;
  font-weight: 800;
}

.chat {
  flex: 1;
  height: 1rpx;
  margin-top: 18rpx;
  padding-bottom: 18rpx;
}

.message-row {
  margin-bottom: 20rpx;
}

.message-row.user {
  display: flex;
  justify-content: flex-end;
}

.message-row.assistant {
  display: block;
}

.bubble {
  max-width: 560rpx;
  padding: 20rpx 22rpx;
  border-radius: 18rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.assistant .bubble {
  background: #fffdf7;
  color: #2b2118;
  box-shadow: 0 10rpx 24rpx rgba(93, 74, 59, 0.08);
}

.user .bubble {
  background: #e94b35;
  color: #fffdf7;
  border-color: #e94b35;
}

.bubble-text {
  font-size: 27rpx;
  line-height: 1.5;
}

.recall-meta {
  margin: 10rpx 0 0 8rpx;
  color: #7b6651;
  font-size: 20rpx;
  font-weight: 700;
}

.loading-bubble {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  width: 116rpx;
  min-height: 62rpx;
}

.typing-dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background: #e94b35;
  opacity: 0.45;
}

.recommend-list {
  margin-top: 16rpx;
}

.recommend-card {
  display: flex;
  gap: 16rpx;
  margin-bottom: 16rpx;
  padding: 16rpx;
  border-radius: 18rpx;
  background: #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  box-shadow: 0 14rpx 26rpx rgba(93, 74, 59, 0.08);
}

.dish-cover {
  position: relative;
  flex: 0 0 148rpx;
  width: 148rpx;
  height: 148rpx;
  overflow: hidden;
  border-radius: 14rpx;
  background: linear-gradient(135deg, #ffd64e, #ff8b4a 58%, #e94b35);
}

.dish-cover image {
  width: 100%;
  height: 100%;
}

.dish-cover text {
  position: absolute;
  left: 18rpx;
  bottom: 16rpx;
  color: #fffdf7;
  font-size: 38rpx;
  font-weight: 900;
}

.dish-info {
  flex: 1;
  min-width: 0;
}

.dish-head,
.dish-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12rpx;
}

.dish-name {
  flex: 1;
  min-width: 0;
  color: #241811;
  font-size: 30rpx;
  font-weight: 900;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.dish-price {
  color: #e94b35;
  font-size: 30rpx;
  font-weight: 900;
}

.dish-place {
  display: block;
  margin-top: 8rpx;
  color: #8a7a68;
  font-size: 22rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.dish-reason {
  display: block;
  height: 66rpx;
  margin-top: 10rpx;
  color: #5d4a3b;
  font-size: 23rpx;
  line-height: 1.36;
  overflow: hidden;
}

.dish-actions {
  margin-top: 12rpx;
}

.dish-score {
  color: #4f8f20;
  font-size: 23rpx;
  font-weight: 900;
}

.want-btn {
  width: 108rpx;
  height: 50rpx;
  border-radius: 999rpx;
  background: #241811;
  color: #fffdf7;
  font-size: 22rpx;
  font-weight: 900;
}

.notice {
  margin-bottom: 14rpx;
  padding: 14rpx 18rpx;
  border-radius: 14rpx;
  background: rgba(233, 75, 53, 0.1);
  color: #a93a28;
  font-size: 23rpx;
  font-weight: 800;
}

.composer {
  display: flex;
  align-items: center;
  gap: 14rpx;
  padding: 14rpx;
  border-radius: 18rpx;
  background: rgba(255, 253, 247, 0.96);
  border: 2rpx solid rgba(43, 33, 24, 0.1);
  box-shadow: 0 -10rpx 26rpx rgba(93, 74, 59, 0.08);
}

.composer-input {
  flex: 1;
  height: 72rpx;
  padding: 0 18rpx;
  border-radius: 12rpx;
  background: #fff7ea;
  color: #241811;
  font-size: 26rpx;
}

.send-btn {
  width: 116rpx;
  height: 72rpx;
  border-radius: 12rpx;
  background: #e94b35;
  color: #fffdf7;
  font-size: 25rpx;
  font-weight: 900;
}

.send-btn.disabled {
  opacity: 0.45;
}
</style>
