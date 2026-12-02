<template>
  <view class="bottom-nav">
    <view
      v-for="item in items"
      :key="item.key"
      :class="[
        'nav-item',
        {
          active: activePage === item.key
        }
      ]"
      @click="openPage(item)"
    >
      <text class="nav-icon">
        {{ item.icon }}
      </text>

      <text class="nav-label">
        {{ item.label }}
      </text>

      <view
        v-if="activePage === item.key"
        class="active-dot"
      ></view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'

const props = defineProps({
  activePage: {
    type: String,
    required: true
  }
})

const navigating = ref(false)

/**
 * 应用一级导航。
 *
 * 预算和目标是两个相互独立的一级功能。
 */
const items = [
  {
    key: 'home',
    label: '账单',
    icon: '⌂',
    url: '/pages/home/index'
  },
  {
    key: 'statistics',
    label: '统计',
    icon: '▥',
    url: '/pages/statistics/index'
  },
  {
    key: 'assistant',
    label: '小芽',
    icon: '✦',
    url: '/pages/assistant/index'
  },
  {
    key: 'budget',
    label: '预算',
    icon: '◌',
    url: '/pages/budget/index'
  },
  {
    key: 'savings',
    label: '目标',
    icon: '◎',
    url: '/pages/savings/index'
  },
  {
    key: 'profile',
    label: '我的',
    icon: '●',
    url: '/pages/profile/index'
  }
]

/**
 * 打开选中的一级页面。
 */
function openPage(item) {
  if (
    props.activePage === item.key ||
    navigating.value
  ) {
    return
  }

  navigating.value = true

  uni.redirectTo({
    url: item.url,
    complete: () => {
      navigating.value = false
    }
  })
}
</script>

<style scoped>
.bottom-nav {
  position: fixed;
  right: 50%;
  bottom: 0;
  left: auto;
  z-index: 100;
  display: flex;
  width: 100%;
  max-width: 720px;
  justify-content: space-between;
  transform: translateX(50%);
  padding:
    12rpx 18rpx
    calc(10rpx + env(safe-area-inset-bottom));
  border-top: 1px solid #e1e6e1;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 -4rpx 18rpx rgba(47, 58, 52, 0.035);
}

.nav-item {
  position: relative;
  display: flex;
  min-width: 88rpx;
  padding: 4rpx 6rpx;
  flex-direction: column;
  align-items: center;
  gap: 3rpx;
  color: #929b95;
}

.nav-item.active {
  color: #496153;
  font-weight: 600;
}

.nav-icon {
  display: flex;
  width: 46rpx;
  height: 40rpx;
  align-items: center;
  justify-content: center;
  border-radius: 13rpx;
  font-size: 27rpx;
  line-height: 40rpx;
}

.nav-item.active .nav-icon {
  background: #f1f7ed;
  color: #496153;
}

.nav-label {
  font-size: 18rpx;
}

.active-dot {
  display: none;
}

@media (max-width: 380px) {
  .bottom-nav {
    padding-right: 10rpx;
    padding-left: 10rpx;
  }

  .nav-item {
    min-width: 76rpx;
  }

  .nav-label {
    font-size: 17rpx;
  }
}
</style>
