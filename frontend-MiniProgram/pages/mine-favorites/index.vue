<template>
  <view class="page mine-sub-page">
    <view class="sub-tabs">
      <view :class="['sub-tab', activeTab === 'favorite' ? 'active' : '']" @tap="switchTab('favorite')">收藏</view>
      <view :class="['sub-tab', activeTab === 'eatList' ? 'active' : '']" @tap="switchTab('eatList')">想吃</view>
    </view>

    <view v-if="activeTab === 'favorite'" class="list">
      <view v-for="item in favorites" :key="item.id" class="mini-card" @tap="goFavoriteDetail(item)">
        <view class="food-art mini-art"><text>{{ shortName(favoriteTitle(item)) }}</text></view>
        <view class="mini-info">
          <text class="mini-title">{{ favoriteTitle(item) }}</text>
          <text class="mini-sub">{{ favoriteSub(item) }}</text>
        </view>
        <button class="small-action danger" @tap.stop="removeFavorite(item.id)">取消</button>
      </view>
      <view v-if="!favorites.length" class="empty">还没有收藏。</view>
    </view>

    <view v-if="activeTab === 'eatList'" class="list">
      <view v-for="item in eatList" :key="item.id" class="mini-card" @tap="goDetail(item.dish && item.dish.id)">
        <view class="food-art mini-art"><text>{{ shortName(item.dish && item.dish.name) }}</text></view>
        <view class="mini-info">
          <text class="mini-title">{{ item.dish ? item.dish.name : '想吃菜品' }}</text>
          <text class="mini-sub">想吃 · {{ item.dish ? item.dish.merchantName : '' }}</text>
        </view>
        <view class="item-actions">
          <button class="small-action" @tap.stop="markEaten(item.id)">已吃</button>
          <button class="small-action danger" @tap.stop="removeEatList(item.id)">移除</button>
        </view>
      </view>
      <view v-if="!eatList.length" class="empty">想吃清单是空的。</view>
    </view>
  </view>
</template>

<script>
import { deleteEatList, deleteFavorite, fetchEatList, fetchFavorites, markEatListEaten } from '../../services/student.js'

const tabs = ['favorite', 'eatList']

export default {
  data() {
    return {
      activeTab: 'favorite',
      loadedTabs: {},
      favorites: [],
      eatList: []
    }
  },
  onLoad(options = {}) {
    this.activeTab = tabs.includes(options.tab) ? options.tab : 'favorite'
  },
  onShow() {
    this.loadActiveTab(true)
  },
  methods: {
    switchTab(tab) {
      if (!tabs.includes(tab)) return
      this.activeTab = tab
      this.loadActiveTab()
    },
    loadActiveTab(force = false) {
      if (!force && this.loadedTabs[this.activeTab]) return
      if (this.activeTab === 'eatList') {
        this.loadEatList()
        return
      }
      this.loadFavorites()
    },
    async loadFavorites() {
      try {
        const data = await fetchFavorites({ size: 50 })
        this.favorites = data.records || []
        this.loadedTabs.favorite = true
      } catch (error) {
        uni.showToast({ title: error.message || '收藏加载失败', icon: 'none' })
      }
    },
    async loadEatList() {
      try {
        const data = await fetchEatList({ size: 50 })
        this.eatList = data.records || []
        this.loadedTabs.eatList = true
      } catch (error) {
        uni.showToast({ title: error.message || '想吃加载失败', icon: 'none' })
      }
    },
    async removeFavorite(id) {
      await deleteFavorite(id)
      this.favorites = this.favorites.filter((item) => item.id !== id)
      uni.showToast({ title: '已取消收藏', icon: 'success' })
    },
    async markEaten(id) {
      await markEatListEaten(id)
      this.eatList = this.eatList.filter((item) => item.id !== id)
      uni.showToast({ title: '已标记已吃', icon: 'success' })
    },
    async removeEatList(id) {
      await deleteEatList(id)
      this.eatList = this.eatList.filter((item) => item.id !== id)
      uni.showToast({ title: '已移除', icon: 'success' })
    },
    shortName(name) {
      return name ? name.slice(0, 2) : '饭'
    },
    favoritePost(item) {
      return item.post || item.share || item.studentPost || {}
    },
    favoriteTitle(item) {
      if (item.targetType === 'POST') {
        const post = this.favoritePost(item)
        return post.title || post.foodName || '同学分享'
      }
      return item.dish ? item.dish.name : '菜品'
    },
    favoriteSub(item) {
      if (item.targetType === 'POST') {
        const post = this.favoritePost(item)
        return `${post.shopName || '分享'} · ${post.likeCount || 0} 赞`
      }
      return item.dish ? `${item.dish.canteenName || ''} · ¥${item.dish.price || '-'}` : '菜品收藏'
    },
    goFavoriteDetail(item) {
      if (item.targetType === 'POST') {
        this.goPostDetail(item.targetId)
        return
      }
      this.goDetail(item.targetId || (item.dish && item.dish.id))
    },
    goDetail(id) {
      if (!id) return
      uni.navigateTo({ url: `/pages/dish-detail/index?id=${id}` })
    },
    goPostDetail(id) {
      if (!id) return
      uni.navigateTo({ url: `/pages/post-detail/index?id=${id}` })
    }
  }
}
</script>

<style>
.sub-tabs {
  display: flex;
  gap: 14rpx;
  padding: 8rpx;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  border-radius: 999rpx;
  background: #fffdf7;
}

.sub-tab {
  flex: 1;
  height: 64rpx;
  border-radius: 999rpx;
  color: #8a7a68;
  text-align: center;
  line-height: 64rpx;
  font-size: 25rpx;
  font-weight: 900;
}

.sub-tab.active {
  background: #e94b35;
  color: #fffdf7;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  margin-top: 22rpx;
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

.item-actions {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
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
