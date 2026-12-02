<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        编辑资料
      </text>

      <view class="header-space"></view>
    </view>

    <view v-if="loading" class="state">
      正在加载个人资料...
    </view>

    <view v-else class="form-card">
      <view class="avatar-section">
        <view class="avatar-wrapper">
          <image
            v-if="avatarPreview"
            class="avatar-image"
            :src="avatarPreview"
            mode="aspectFill"
          />

          <view v-else class="avatar-placeholder">
            {{ avatarLetter }}
          </view>
        </view>

        <button
          class="avatar-button"
          :disabled="uploading || saving"
          @click="chooseAvatar"
        >
          {{ uploading ? '正在上传...' : '更换头像' }}
        </button>

        <text class="avatar-tip">
          支持 JPG、PNG、WebP，图片不能超过5MB
        </text>
      </view>

      <view class="divider"></view>

      <view class="form-item">
        <text class="form-label">
          用户名
        </text>

        <input
          class="form-input disabled-input"
          :value="profile.username"
          disabled
        />
      </view>

      <text class="form-tip">
        用户名是登录账号，暂时不能修改
      </text>

      <view class="form-item nickname-item">
        <text class="form-label">
          昵称
        </text>

        <input
          v-model="nickname"
          class="form-input"
          type="text"
          maxlength="30"
          placeholder="请输入昵称"
        />
      </view>

      <text class="form-tip">
        昵称最多30个字符，将显示在“我的”页面
      </text>

      <button
        class="save-button"
        :disabled="saving || uploading"
        @click="saveProfile"
      >
        {{ saving ? '正在保存...' : '保存修改' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import {
  BASE_URL,
  request,
  resolveFileUrl
} from '../../utils/request.js'

const profile = ref({})
const nickname = ref('')
const avatarUrl = ref(null)
const localAvatarPath = ref('')

const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)

/**
 * 优先显示刚选择的本地图片；
 * 没有新图片时，显示服务器中保存的头像。
 */
const avatarPreview = computed(() => {
  if (localAvatarPath.value) {
    return localAvatarPath.value
  }

  return resolveFileUrl(avatarUrl.value)
})

/**
 * 没有头像时，用昵称或用户名的第一个字作为默认头像。
 */
const avatarLetter = computed(() => {
  const name =
    nickname.value ||
    profile.value.username ||
    '芽'

  return name.charAt(0)
})

async function loadProfile() {
  loading.value = true

  try {
    const response = await request({
      url: '/api/users/me',
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(response.msg || '个人资料加载失败')
    }

    profile.value = response.data
    nickname.value = response.data.nickname || ''
    avatarUrl.value = response.data.avatarUrl || null
  } catch (error) {
    showError(error, '个人资料加载失败')
  } finally {
    loading.value = false
  }
}

/**
 * 打开系统相册或相机，让用户选择一张图片。
 */
function chooseAvatar() {
  if (uploading.value || saving.value) {
    return
  }

  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],

    success: async (result) => {
      const filePath = result.tempFilePaths[0]

      if (!filePath) {
        return
      }

      // 先显示本地预览，用户可以立刻看到选择结果。
      localAvatarPath.value = filePath

      await uploadAvatar(filePath)
    },

    fail: (error) => {
      // 用户主动取消选择图片时，不需要显示错误。
      if (
        error &&
        error.errMsg &&
        error.errMsg.includes('cancel')
      ) {
        return
      }

      showError(error, '选择图片失败')
    }
  })
}

/**
 * 使用 multipart/form-data 上传图片。
 *
 * uni.uploadFile 会自动生成文件上传需要的 Content-Type 和 boundary，
 * 所以这里不能手动设置 Content-Type。
 */
function uploadAvatar(filePath) {
  uploading.value = true

  const token = uni.getStorageSync('token')

  return new Promise((resolve) => {
    uni.uploadFile({
      url: `${BASE_URL}/api/users/avatar`,
      filePath,
      name: 'file',
      header: {
        Authorization: `Bearer ${token}`
      },

      success: (uploadResponse) => {
        let responseBody

        try {
          responseBody =
            typeof uploadResponse.data === 'string'
              ? JSON.parse(uploadResponse.data)
              : uploadResponse.data
        } catch (error) {
          localAvatarPath.value = ''

          uni.showToast({
            title: '服务器返回的数据格式不正确',
            icon: 'none'
          })

          return
        }

        if (
          uploadResponse.statusCode < 200 ||
          uploadResponse.statusCode >= 300 ||
          responseBody.code !== 1 ||
          !responseBody.data ||
          !responseBody.data.avatarUrl
        ) {
          localAvatarPath.value = ''

          uni.showToast({
            title:
              responseBody.msg ||
              '头像上传失败',
            icon: 'none'
          })

          return
        }

        // 保存服务器返回的相对地址，稍后随个人资料一起提交。
        avatarUrl.value = responseBody.data.avatarUrl

        uni.showToast({
          title: '头像上传成功',
          icon: 'success'
        })

        resolve()
      },

      fail: (error) => {
        localAvatarPath.value = ''
        showError(error, '头像上传失败')
      },

      complete: () => {
        uploading.value = false
      }
    })
  })
}

async function saveProfile() {
  const newNickname = nickname.value.trim()

  if (!newNickname) {
    uni.showToast({
      title: '昵称不能为空',
      icon: 'none'
    })
    return
  }

  if (newNickname.length > 30) {
    uni.showToast({
      title: '昵称不能超过30个字符',
      icon: 'none'
    })
    return
  }

  if (saving.value || uploading.value) {
    return
  }

  saving.value = true

  try {
    const response = await request({
      url: '/api/users/me',
      method: 'PUT',
      data: {
        nickname: newNickname,
        avatarUrl: avatarUrl.value || null
      }
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(response.msg || '个人资料保存失败')
    }

    profile.value = response.data
    nickname.value = response.data.nickname
    avatarUrl.value = response.data.avatarUrl || null
    localAvatarPath.value = ''

    uni.showToast({
      title: '保存成功',
      icon: 'success'
    })

    setTimeout(() => {
      uni.navigateBack()
    }, 800)
  } catch (error) {
    showError(error, '个人资料保存失败')
  } finally {
    saving.value = false
  }
}

function showError(error, defaultMessage) {
  const message =
    (error && (
      error.msg ||
      error.message ||
      error.errMsg
    )) ||
    defaultMessage

  uni.showToast({
    title: message,
    icon: 'none'
  })
}

function goBack() {
  uni.navigateBack()
}

onLoad(() => {
  loadProfile()
})
</script>

<style>
page {
  min-height: 100%;
  background: #f7faf4;
}

.page {
  min-height: 100vh;
  box-sizing: border-box;
  padding: 36rpx;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 40rpx;
}

.back-button,
.header-space {
  width: 64rpx;
  height: 64rpx;
}

.back-button {
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 20rpx;
  background: #e6f2df;
  color: #417553;
  font-size: 52rpx;
  line-height: 64rpx;
}

.page-title {
  color: #315c42;
  font-size: 36rpx;
  font-weight: 700;
}

.form-card {
  padding: 36rpx 28rpx;
  border: 1px solid #e6eee3;
  border-radius: 28rpx;
  background: #ffffff;
  box-shadow: 0 12rpx 32rpx rgba(70, 105, 76, 0.06);
}

.avatar-section {
  display: flex;
  align-items: center;
  flex-direction: column;
}

.avatar-wrapper,
.avatar-image,
.avatar-placeholder {
  width: 156rpx;
  height: 156rpx;
  border-radius: 50%;
}

.avatar-wrapper {
  overflow: hidden;
  border: 6rpx solid #edf5e9;
  background: #d9efcc;
}

.avatar-image {
  display: block;
}

.avatar-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #417553;
  font-size: 56rpx;
  font-weight: 700;
}

.avatar-button {
  min-width: 190rpx;
  margin: 24rpx 0 0;
  padding: 0 28rpx;
  border: 1px solid #cfe0ca;
  border-radius: 18rpx;
  background: #f6faf3;
  color: #417553;
  font-size: 26rpx;
  line-height: 68rpx;
}

.avatar-button::after,
.save-button::after {
  border: none;
}

.avatar-tip {
  margin-top: 14rpx;
  color: #9aa39c;
  font-size: 21rpx;
}

.divider {
  height: 1px;
  margin: 36rpx 0;
  background: #edf1eb;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.nickname-item {
  margin-top: 36rpx;
}

.form-label {
  color: #315c42;
  font-size: 28rpx;
  font-weight: 600;
}

.form-input {
  height: 88rpx;
  box-sizing: border-box;
  padding: 0 24rpx;
  border: 1px solid #dce8d9;
  border-radius: 20rpx;
  background: #fbfdf9;
  color: #34483a;
  font-size: 28rpx;
}

.disabled-input {
  background: #f3f6f1;
  color: #9aa39c;
}

.form-tip {
  display: block;
  margin-top: 12rpx;
  color: #9aa39c;
  font-size: 22rpx;
  line-height: 34rpx;
}

.save-button {
  margin-top: 52rpx;
  border: none;
  border-radius: 22rpx;
  background: #78ad73;
  color: #ffffff;
  font-size: 29rpx;
  font-weight: 600;
  line-height: 88rpx;
}

.save-button[disabled],
.avatar-button[disabled] {
  opacity: 0.6;
}

.state {
  padding: 80rpx 20rpx;
  color: #8a968d;
  text-align: center;
  font-size: 26rpx;
}
</style>
