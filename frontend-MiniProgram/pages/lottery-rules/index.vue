<template>
  <view class="page lottery-rules-page">
    <view class="rules-hero">
      <text class="rules-kicker">美食盲盒</text>
      <text class="rules-title">抽签规则</text>
      <text class="rules-subtitle">先选想抽的范围，再把今天吃什么交给盲盒。</text>
    </view>

    <view class="rules-card">
      <text class="section-title">三种抽法</text>
      <view class="rule-item">
        <text class="rule-name">随缘抽</text>
        <text class="rule-copy">默认抽法，从当前可抽内容里随机揭晓一份结果。</text>
      </view>
      <view class="rule-item">
        <text class="rule-name">条件抽</text>
        <text class="rule-copy">先按设置面板里的预算上限和最低评分筛选，再抽出结果。</text>
      </view>
      <view class="rule-item">
        <text class="rule-name">收藏抽</text>
        <text class="rule-copy">只从你的收藏范围里抽，适合在备选里快速拍板。</text>
      </view>
    </view>

    <view class="rules-card">
      <text class="section-title">抽到之后</text>
      <text class="rule-copy">可以再抽一次、收藏结果、领取可用优惠券，也可以直接查看或下单。</text>
    </view>
  </view>
</template>

<style>
.lottery-rules-page {
  padding-top: 28rpx;
  padding-bottom: 48rpx;
}

.rules-hero {
  padding: 34rpx;
  border-radius: 36rpx;
  background:
    linear-gradient(135deg, #fff0e5 0%, #ffe1ce 56%, #fff7e9 100%);
  border: 2rpx solid rgba(233, 75, 53, 0.08);
  box-shadow: 0 20rpx 42rpx rgba(153, 71, 0, 0.08);
}

.rules-kicker {
  display: block;
  color: #ff7200;
  font-size: 22rpx;
  font-weight: 900;
}

.rules-title {
  display: block;
  margin-top: 10rpx;
  color: #241811;
  font-size: 44rpx;
  font-weight: 900;
  line-height: 1.16;
}

.rules-subtitle {
  display: block;
  margin-top: 14rpx;
  color: #7b6046;
  font-size: 25rpx;
  font-weight: 700;
  line-height: 1.45;
}

.rules-card {
  margin-top: 22rpx;
  padding: 28rpx;
  border-radius: 32rpx;
  background: #fffdf7;
  border: 2rpx solid rgba(43, 33, 24, 0.08);
  box-shadow: 0 16rpx 30rpx rgba(93, 74, 59, 0.06);
}

.rule-item {
  margin-top: 22rpx;
  padding-top: 22rpx;
  border-top: 2rpx solid rgba(43, 33, 24, 0.06);
}

.rule-item:first-of-type {
  margin-top: 20rpx;
  padding-top: 0;
  border-top: 0;
}

.rule-name {
  display: block;
  color: #241811;
  font-size: 29rpx;
  font-weight: 900;
}

.rule-copy {
  display: block;
  margin-top: 10rpx;
  color: #6f5e4e;
  font-size: 25rpx;
  font-weight: 700;
  line-height: 1.5;
}
</style>
