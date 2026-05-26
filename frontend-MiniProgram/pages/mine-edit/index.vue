<template>
  <view class="page edit-page">
    <view class="edit-card">
      <view class="avatar-editor" @tap="chooseAvatar">
        <image v-if="profileForm.avatar" :src="avatarUrl(profileForm.avatar)" mode="aspectFill" />
        <text v-else>{{ profileForm.nickname ? profileForm.nickname.slice(0, 1) : '饭' }}</text>
        <view class="avatar-tip">换头像</view>
      </view>

      <view class="form-row">
        <text class="label">昵称</text>
        <input v-model="profileForm.nickname" placeholder="怎么称呼你" />
      </view>
      <view class="form-row">
        <text class="label">手机</text>
        <input v-model="profileForm.phone" type="number" placeholder="选填" />
      </view>

      <view class="edit-actions">
        <button class="ghost-btn" @tap="cancel">取消</button>
        <button class="primary-btn" @tap="saveProfile">保存</button>
      </view>
    </view>
  </view>
</template>

<script>
import { fetchProfile, updateProfile, uploadStudentImage } from '../../services/student.js'
import { assetUrl } from '../../utils/request.js'

export default {
  data() {
    return {
      profileForm: {
        nickname: '',
        phone: '',
        avatar: ''
      }
    }
  },
  onShow() {
    this.loadProfile()
  },
  methods: {
    async loadProfile() {
      try {
        const profile = (await fetchProfile()) || {}
        this.profileForm = {
          nickname: profile.nickname || '',
          phone: profile.phone || '',
          avatar: profile.avatar || ''
        }
      } catch (error) {
        uni.showToast({ title: error.message || '资料加载失败', icon: 'none' })
      }
    },
    chooseAvatar() {
      uni.chooseImage({
        count: 1,
        sizeType: ['compressed'],
        sourceType: ['album', 'camera'],
        success: async (result) => {
          try {
            uni.showLoading({ title: '上传中' })
            const data = await uploadStudentImage(result.tempFilePaths[0], 'avatar')
            this.profileForm.avatar = data.url
            uni.hideLoading()
            uni.showToast({ title: '头像已更新', icon: 'success' })
          } catch (error) {
            uni.hideLoading()
            uni.showToast({ title: error.message || '上传失败', icon: 'none' })
          }
        }
      })
    },
    async saveProfile() {
      try {
        await updateProfile({
          nickname: this.profileForm.nickname,
          phone: this.profileForm.phone,
          avatar: this.profileForm.avatar
        })
        uni.showToast({ title: '资料已更新', icon: 'success' })
        setTimeout(() => uni.navigateBack(), 400)
      } catch (error) {
        uni.showToast({ title: error.message || '保存失败', icon: 'none' })
      }
    },
    cancel() {
      uni.navigateBack()
    },
    avatarUrl(avatar) {
      return assetUrl(avatar)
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

.avatar-editor {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 150rpx;
  height: 150rpx;
  margin: 10rpx auto 32rpx;
  border-radius: 46rpx;
  background: linear-gradient(135deg, #ffd64e, #e94b35);
  color: #fffdf7;
  font-size: 54rpx;
  font-weight: 900;
  overflow: hidden;
}

.avatar-editor image {
  width: 100%;
  height: 100%;
}

.avatar-tip {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 42rpx;
  background: rgba(43, 33, 24, 0.62);
  color: #fffdf7;
  text-align: center;
  font-size: 20rpx;
  line-height: 42rpx;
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
