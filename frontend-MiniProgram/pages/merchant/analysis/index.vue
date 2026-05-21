<template>
  <view class="page analysis-page">
    <view class="top-bar">
      <view class="back" @tap="goBack"></view>
      <view>
        <text class="eyebrow">Ops Copilot</text>
        <text class="page-title">AI 经营分析</text>
      </view>
      <view class="status-dot" :class="{ muted: moduleUnavailable }"></view>
    </view>

    <view class="summary-panel">
      <text class="summary-title">今日经营数据</text>
      <text class="summary-sub">汇总今日互动、反馈、热门菜品和待处理事项，生成可执行的经营建议。</text>
      <button class="refresh-btn" :class="{ disabled: sending }" @tap="sendPreset(defaultPrompt)">生成今日分析</button>
    </view>

    <view class="prompt-row">
      <view v-for="item in quickPrompts" :key="item" class="prompt-chip" @tap="sendPreset(item)">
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
        class="message-wrap"
        :class="message.role"
      >
        <view class="bubble">
          <text class="bubble-text">{{ message.content }}</text>
        </view>
      </view>

      <view v-if="sending" id="msg-loading" class="message-wrap assistant">
        <view class="bubble loading-bubble">
          <view class="typing-dot"></view>
          <view class="typing-dot"></view>
          <view class="typing-dot"></view>
        </view>
      </view>
    </scroll-view>

    <view v-if="moduleUnavailable" class="notice">
      <text>经营分析暂时不可用，已保留卖家工作台其他功能。</text>
    </view>

    <view class="composer">
      <input
        v-model="draft"
        class="composer-input"
        confirm-type="send"
        placeholder="例如：帮我看今天最大风险"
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
import { chatWithMerchantLlmRecommendation } from '../../../services/merchant.js'
import { hasToken } from '../../../utils/request.js'

const CONVERSATION_KEY = 'eatnow_merchant_analysis_conversation_id'

export default {
  data() {
    return {
      conversationId: '',
      draft: '',
      sending: false,
      moduleUnavailable: false,
      scrollIntoView: '',
      defaultPrompt: '请根据今天的经营数据给我一份经营分析',
      quickPrompts: ['今日亮点', '最大风险', '明日建议'],
      messages: [
        {
          id: 'welcome',
          role: 'assistant',
          content: '我会读取你今天的经营快照，重点看互动、反馈、热门菜品和待处理问题。'
        }
      ]
    }
  },
  onLoad() {
    this.conversationId = uni.getStorageSync(CONVERSATION_KEY) || ''
  },
  methods: {
    goBack() {
      uni.navigateBack({
        fail: () => uni.navigateTo({ url: '/pages/merchant/index/index' })
      })
    },
    requireLogin() {
      if (hasToken()) {
        return true
      }
      uni.showToast({ title: '请先登录卖家账号', icon: 'none' })
      setTimeout(() => {
        uni.navigateTo({ url: '/pages/merchant/index/index' })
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
        const data = await chatWithMerchantLlmRecommendation({
          conversationId: this.conversationId || undefined,
          message: content,
          limit: 0
        })
        this.conversationId = data.conversationId || this.conversationId
        if (this.conversationId) {
          uni.setStorageSync(CONVERSATION_KEY, this.conversationId)
        }
        this.addMessage({
          role: 'assistant',
          content: data.reply || '今天的数据已经同步，但暂时没有生成新的分析。'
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
        ...message
      })
      this.$nextTick(this.scrollToBottom)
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
      if (message.includes('401')) {
        return '登录状态过期了，请回到卖家工作台重新登录。'
      }
      if (message.includes('404')) {
        return '还没有找到已审核通过的卖家资料，先完善入驻信息。'
      }
      if (message.includes('400')) {
        return '当前店铺状态还不能生成经营分析，请确认已审核通过且未停用。'
      }
      return '这次没有连上经营分析，请稍后再试。'
    }
  }
}
</script>

<style>
.analysis-page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  padding: 68rpx 28rpx 24rpx;
  background:
    linear-gradient(90deg, rgba(36, 24, 17, 0.04) 1rpx, transparent 1rpx),
    linear-gradient(180deg, rgba(36, 24, 17, 0.04) 1rpx, transparent 1rpx),
    radial-gradient(circle at 18% 8%, rgba(255, 214, 78, 0.34), transparent 260rpx),
    radial-gradient(circle at 86% 12%, rgba(233, 75, 53, 0.16), transparent 250rpx),
    #fff7ea;
  background-size: 44rpx 44rpx, 44rpx 44rpx, auto, auto, auto;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.back {
  position: relative;
  width: 58rpx;
  height: 58rpx;
  border-radius: 16rpx;
  background: #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.1);
}

.back::before {
  content: "";
  position: absolute;
  left: 22rpx;
  top: 18rpx;
  width: 18rpx;
  height: 18rpx;
  border-left: 5rpx solid #2b2118;
  border-bottom: 5rpx solid #2b2118;
  transform: rotate(45deg);
}

.eyebrow,
.page-title {
  display: block;
  text-align: center;
}

.eyebrow {
  color: #7f8f2e;
  font-size: 20rpx;
  font-weight: 900;
}

.page-title {
  margin-top: 2rpx;
  color: #241811;
  font-size: 34rpx;
  font-weight: 900;
}

.status-dot {
  width: 24rpx;
  height: 24rpx;
  border-radius: 50%;
  background: #7fbd41;
  box-shadow: 0 0 0 10rpx rgba(127, 189, 65, 0.12);
}

.status-dot.muted {
  background: #e94b35;
  box-shadow: 0 0 0 10rpx rgba(233, 75, 53, 0.12);
}

.summary-panel {
  margin-top: 26rpx;
  padding: 30rpx;
  border-radius: 18rpx;
  background: #241811;
  color: #fffdf7;
  box-shadow: 0 24rpx 40rpx rgba(36, 24, 17, 0.16);
}

.summary-title,
.summary-sub {
  display: block;
}

.summary-title {
  font-size: 42rpx;
  font-weight: 900;
}

.summary-sub {
  width: 560rpx;
  margin-top: 12rpx;
  color: rgba(255, 253, 247, 0.72);
  font-size: 24rpx;
  line-height: 1.42;
}

.refresh-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 230rpx;
  height: 68rpx;
  margin-top: 24rpx;
  border-radius: 14rpx;
  background: #ffd64e;
  color: #241811;
  font-size: 25rpx;
  font-weight: 900;
}

.refresh-btn.disabled {
  opacity: 0.48;
}

.prompt-row {
  display: flex;
  gap: 14rpx;
  margin-top: 20rpx;
}

.prompt-chip {
  flex: 1;
  padding: 16rpx 12rpx;
  border-radius: 14rpx;
  background: #fffdf7;
  color: #241811;
  text-align: center;
  font-size: 24rpx;
  font-weight: 900;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.chat {
  flex: 1;
  height: 1rpx;
  margin-top: 20rpx;
  padding-bottom: 18rpx;
}

.message-wrap {
  margin-bottom: 20rpx;
}

.message-wrap.user {
  display: flex;
  justify-content: flex-end;
}

.bubble {
  max-width: 580rpx;
  padding: 20rpx 22rpx;
  border-radius: 16rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
}

.assistant .bubble {
  background: #fffdf7;
  color: #2b2118;
  box-shadow: 0 12rpx 24rpx rgba(93, 74, 59, 0.08);
}

.user .bubble {
  background: #e94b35;
  color: #fffdf7;
  border-color: #e94b35;
}

.bubble-text {
  font-size: 27rpx;
  line-height: 1.5;
  white-space: pre-wrap;
}

.loading-bubble {
  display: flex;
  gap: 10rpx;
  width: 116rpx;
  min-height: 62rpx;
  align-items: center;
  justify-content: center;
}

.typing-dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background: #e94b35;
  opacity: 0.45;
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
  border-radius: 16rpx;
  background: rgba(255, 253, 247, 0.96);
  border: 2rpx solid rgba(43, 33, 24, 0.1);
  box-shadow: 0 -10rpx 30rpx rgba(93, 74, 59, 0.08);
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
