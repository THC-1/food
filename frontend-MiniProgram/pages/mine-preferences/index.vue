<template>
  <view class="page edit-page">
    <view class="edit-card">
      <view class="section-head">
        <view>
          <text class="section-title">偏好设置</text>
          <text class="section-sub">让推荐更懂你的胃口。</text>
        </view>
      </view>

      <view class="form-row">
        <text class="label">最低价</text>
        <input v-model="preferenceForm.minPrice" type="digit" placeholder="0" />
      </view>
      <view class="form-row">
        <text class="label">最高价</text>
        <input v-model="preferenceForm.maxPrice" type="digit" placeholder="30" />
      </view>
      <view class="form-row">
        <text class="label">口味</text>
        <input v-model="preferenceForm.tastePreference" placeholder="如 清淡 / 微辣" />
      </view>
      <view class="form-row">
        <text class="label">忌口</text>
        <input v-model="preferenceForm.avoidTags" placeholder="如 香菜, 海鲜" />
      </view>

      <view class="edit-actions">
        <button class="ghost-btn" @tap="cancel">取消</button>
        <button class="primary-btn" @tap="savePreferences">保存</button>
      </view>
    </view>
  </view>
</template>

<script>
import { fetchPreferences, updatePreferences } from '../../services/student.js'

export default {
  data() {
    return {
      preferenceForm: {
        minPrice: '',
        maxPrice: '',
        tastePreference: '',
        avoidTags: ''
      }
    }
  },
  onShow() {
    this.loadPreferences()
  },
  methods: {
    async loadPreferences() {
      try {
        const preferences = (await fetchPreferences()) || {}
        this.preferenceForm = {
          minPrice: preferences.minPrice === undefined || preferences.minPrice === null ? '' : String(preferences.minPrice),
          maxPrice: preferences.maxPrice === undefined || preferences.maxPrice === null ? '' : String(preferences.maxPrice),
          tastePreference: preferences.tastePreference || '',
          avoidTags: preferences.avoidTags || ''
        }
      } catch (error) {
        uni.showToast({ title: error.message || '偏好加载失败', icon: 'none' })
      }
    },
    async savePreferences() {
      const minPrice = this.preferenceForm.minPrice === '' ? null : Number(this.preferenceForm.minPrice)
      const maxPrice = this.preferenceForm.maxPrice === '' ? null : Number(this.preferenceForm.maxPrice)
      if (minPrice !== null && maxPrice !== null && minPrice > maxPrice) {
        uni.showToast({ title: '最低价不能高于最高价', icon: 'none' })
        return
      }
      try {
        await updatePreferences({
          minPrice,
          maxPrice,
          tastePreference: this.preferenceForm.tastePreference,
          avoidTags: this.preferenceForm.avoidTags
        })
        uni.showToast({ title: '偏好已保存', icon: 'success' })
        setTimeout(() => uni.navigateBack(), 400)
      } catch (error) {
        uni.showToast({ title: error.message || '保存失败', icon: 'none' })
      }
    },
    cancel() {
      uni.navigateBack()
    }
  }
}
</script>

<style>
.edit-card {
  padding: 28rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 30rpx;
  background: #fffdf7;
}

.section-sub {
  display: block;
  margin-top: 8rpx;
  color: #9d8466;
  font-size: 23rpx;
  font-weight: 700;
}

.form-row {
  display: flex;
  align-items: center;
  min-height: 88rpx;
  border-bottom: 2rpx solid rgba(43, 33, 24, 0.06);
}

.label {
  width: 116rpx;
  color: #7b6046;
  font-size: 25rpx;
  font-weight: 900;
}

.form-row input {
  flex: 1;
  height: 86rpx;
  color: #241811;
  font-size: 26rpx;
}

.edit-actions {
  display: flex;
  gap: 14rpx;
  margin-top: 28rpx;
}

.edit-actions button {
  flex: 1;
}
</style>
