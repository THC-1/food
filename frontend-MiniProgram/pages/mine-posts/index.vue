<template>
  <view class="page mine-sub-page">
    <view class="list">
      <view v-for="post in myPosts" :key="post.id" class="mini-card" @tap="goPostDetail(post.id, true)">
        <view class="food-art mini-art"><text>{{ shortName(post.foodName || post.title) }}</text></view>
        <view class="mini-info">
          <text class="mini-title">{{ post.title || post.foodName }}</text>
          <text class="mini-sub">{{ post.shopName }} · {{ post.likeCount || 0 }} 赞</text>
        </view>
        <button class="small-action danger" @tap.stop="removePost(post.id)">删除</button>
      </view>
      <view v-if="!myPosts.length" class="empty">还没有发布过分享。</view>
    </view>
  </view>
</template>

<script>
import { deletePost, fetchMyPosts } from '../../services/student.js'

export default {
  data() {
    return {
      myPosts: []
    }
  },
  onShow() {
    this.loadPosts()
  },
  methods: {
    async loadPosts() {
      try {
        const data = await fetchMyPosts({ size: 20 })
        this.myPosts = data.records || []
      } catch (error) {
        uni.showToast({ title: error.message || '分享加载失败', icon: 'none' })
      }
    },
    removePost(id) {
      uni.showModal({
        title: '删除分享',
        content: '确定删除这条分享吗？',
        success: async (res) => {
          if (!res.confirm) return
          try {
            await deletePost(id)
            this.myPosts = this.myPosts.filter((item) => item.id !== id)
            uni.showToast({ title: '已删除', icon: 'success' })
          } catch (error) {
            uni.showToast({ title: error.message || '删除失败', icon: 'none' })
          }
        }
      })
    },
    shortName(name) {
      return name ? name.slice(0, 2) : '饭'
    },
    goPostDetail(id, fromMine = false) {
      if (!id) return
      uni.navigateTo({ url: `/pages/post-detail/index?id=${id}${fromMine ? '&from=mine' : ''}` })
    }
  }
}
</script>

<style>
.list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.mini-card {
  display: flex;
  align-items: center;
  padding: 20rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 26rpx;
  background: #fffdf7;
}

.mini-art {
  display: flex;
  align-items: flex-end;
  flex: 0 0 104rpx;
  width: 104rpx;
  height: 104rpx;
  margin-right: 18rpx;
  padding: 14rpx;
  color: #fffdf7;
  font-size: 26rpx;
  font-weight: 900;
}

.mini-info {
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

.small-action {
  width: 96rpx;
  height: 50rpx;
  border-radius: 999rpx;
  background: #fff1d1;
  color: #7b6046;
  font-size: 21rpx;
  font-weight: 900;
  line-height: 50rpx;
}

.small-action.danger {
  background: #ffe9e4;
  color: #e94b35;
}
</style>
