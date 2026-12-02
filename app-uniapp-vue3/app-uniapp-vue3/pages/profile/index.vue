<template>
  <view class="page">
	  <view class="brand-bar">
	    <view class="brand-logo">
	      🌱
	    </view>

	    <text class="brand-name">
	      小芽记账
	    </text>
	  </view>
    <view
      v-if="loading"
      class="state"
    >
      正在加载账号信息...
    </view>

    <view
      v-else-if="errorText"
      class="state"
    >
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadProfile"
      >
        重新加载
      </button>
    </view>

    <template v-else>
      <!-- 用户信息直接作为页面头部 -->
      <view class="profile-header">
        <image
          v-if="profile.avatarUrl"
          class="avatar"
          :src="resolveFileUrl(profile.avatarUrl)"
          mode="aspectFill"
        />

        <view v-else class="avatar avatar-placeholder">
          {{ avatarLetter }}
        </view>

        <view class="profile-info">
          <text class="nickname">
            {{ profile.nickname || profile.username }}
          </text>

          <text class="account">
            登录账号：{{ profile.username }}
          </text>

          <text class="user-id">
            用户 ID：{{ profile.id }}
          </text>
        </view>

      </view>

<text class="section-title">
  账号设置
</text>

<view class="settings-list">
  <view
    class="settings-item"
    @click="openEditProfile"
  >
    <view class="settings-content">
      <text class="settings-name">
        个人资料
      </text>

      <text class="settings-description">
        修改头像和昵称
      </text>
    </view>

    <text class="settings-arrow">
      ›
    </text>
  </view>

  <view
    class="settings-item"
    @click="openPasswordPage"
  >
    <view class="settings-content">
      <text class="settings-name">
        修改密码
      </text>

      <text class="settings-description">
        更新账号登录密码
      </text>
    </view>

    <text class="settings-arrow">
      ›
    </text>
  </view>
</view>

<text class="section-title">
  数据管理
</text>

<view class="settings-list">
  <view
    class="settings-item"
    @click="openCategoryPage"
  >
    <view class="settings-content">
      <text class="settings-name">
        分类管理
      </text>

      <text class="settings-description">
        管理收入和支出分类
      </text>
    </view>

    <text class="settings-arrow">
      ›
    </text>
  </view>

  <view
    class="settings-item"
    @click="openExportPage"
  >
    <view class="settings-content">
      <text class="settings-name">
        数据导出
      </text>

      <text class="settings-description">
        下载账单、预算和存钱数据
      </text>
    </view>

    <text class="settings-arrow">
      ›
    </text>
  </view>
</view>
      <view class="logout-section">
        <view
          class="logout-item"
          :class="{ disabled: loggingOut }"
          @click="confirmLogout"
        >
          {{ loggingOut ? '正在退出...' : '退出登录' }}
        </view>
      </view>
    </template>

    <BottomNav active-page="profile" />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import {
  request,
  resolveFileUrl
} from '../../utils/request.js'
import BottomNav from '../../components/BottomNav.vue'

const profile = ref({})
const loading = ref(false)
const loggingOut = ref(false)
const errorText = ref('')

const avatarLetter = computed(() => {
  const name =
    profile.value.nickname ||
    profile.value.username ||
    '芽'

  return name.charAt(0)
})

async function loadProfile() {
  loading.value = true
  errorText.value = ''

  try {
    const response = await request({
      url: '/api/users/me',
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '账号信息加载失败'
      )
    }

    profile.value = response.data
  } catch (error) {
    errorText.value =
      (error && (error.msg || error.message)) ||
      '账号信息加载失败，请重试'
  } finally {
    loading.value = false
  }
}
function openPasswordPage() {
  uni.navigateTo({
    url: '/pages/profile/password'
  })
}
function openEditProfile() {
  uni.navigateTo({
    url: '/pages/profile/edit'
  })
}

function confirmLogout() {
  if (loggingOut.value) {
    return
  }

  uni.showModal({
    title: '退出登录',
    content: '确定退出当前账号吗？',
    confirmText: '退出',
    confirmColor: '#c65a52',

    success: async (result) => {
      if (!result.confirm) {
        return
      }

      loggingOut.value = true

      try {
        const response = await request({
          url: '/api/users/logout',
          method: 'POST'
        })

        if (response.code !== 1) {
          throw new Error(
            response.msg || '退出登录失败'
          )
        }

        uni.removeStorageSync('token')

        uni.reLaunch({
          url: '/pages/index/index'
        })
      } catch (error) {
        const message =
          error &&
          (error.msg || error.message)

        uni.showToast({
          title:
            message ||
            '退出登录失败，请重试',
          icon: 'none'
        })
      } finally {
        loggingOut.value = false
      }
    }
  })
}
function openExportPage() {
  uni.navigateTo({
    url: '/pages/profile/export'
  })
}
function openCategoryPage() {
  uni.navigateTo({
    url: '/pages/categories/index'
  })
}
onShow(() => {
  loadProfile()
})
</script>

<style>
page {
  min-height: 100%;
  background: #f5f7f3;
}

.page {
  min-height: 100vh;
  box-sizing: border-box;
  padding: 56rpx 32rpx 170rpx;
}

.profile-header {
  position: relative;
  display: flex;
  align-items: center;
  padding: 36rpx 28rpx;
  border: 1px solid #e4ebe1;
  border-radius: 24rpx;
  background: #ffffff;
}

.avatar {
  width: 112rpx;
  height: 112rpx;
  flex-shrink: 0;
  border-radius: 50%;
  background: #dcebd6;
}

.avatar-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #477250;
  font-size: 42rpx;
  font-weight: 600;
}

.profile-info {
  display: flex;
  min-width: 0;
  margin-left: 24rpx;
  flex-direction: column;
}

.nickname {
  overflow: hidden;
  color: #2f4034;
  font-size: 34rpx;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.account,
.user-id {
  margin-top: 8rpx;
  color: #89928b;
  font-size: 23rpx;
}

.section-title {
  display: block;
  margin: 42rpx 8rpx 16rpx;
  color: #7d877f;
  font-size: 24rpx;
}

.settings-list {
  overflow: hidden;
  border: 1px solid #e4ebe1;
  border-radius: 20rpx;
  background: #ffffff;
}

.settings-item {
  display: flex;
  min-height: 106rpx;
  align-items: center;
  justify-content: space-between;
  padding: 18rpx 26rpx;
}

.settings-content {
  display: flex;
  flex-direction: column;
}

.settings-name {
  color: #344239;
  font-size: 28rpx;
}

.settings-description {
  margin-top: 7rpx;
  color: #9aa19c;
  font-size: 22rpx;
}

.settings-arrow {
  color: #a8b0aa;
  font-size: 40rpx;
  font-weight: 300;
}

.logout-section {
  margin-top: 28rpx;
  overflow: hidden;
  border: 1px solid #ebe5e2;
  border-radius: 20rpx;
  background: #ffffff;
}

.logout-item {
  padding: 30rpx;
  color: #bd5b53;
  text-align: center;
  font-size: 27rpx;
}

.logout-item.disabled {
  opacity: 0.55;
}

.state {
  padding: 100rpx 24rpx;
  color: #89928b;
  text-align: center;
  font-size: 25rpx;
}

.retry-button {
  margin-top: 28rpx;
  border: 1px solid #d5e1d2;
  border-radius: 16rpx;
  background: #ffffff;
  color: #52775a;
  font-size: 25rpx;
  line-height: 72rpx;
}

.retry-button::after {
  border: none;
}
.brand-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-bottom: 32rpx;
}

.brand-logo {
  display: flex;
  width: 64rpx;
  height: 64rpx;
  align-items: center;
  justify-content: center;
  border-radius: 18rpx;
  background: #dcebd6;
  font-size: 34rpx;
}

.brand-name {
  color: #395842;
  font-size: 31rpx;
  font-weight: 600;
  letter-spacing: 1rpx;
}
.settings-item + .settings-item {
  border-top: 1px solid #edf1eb;
}
</style>
