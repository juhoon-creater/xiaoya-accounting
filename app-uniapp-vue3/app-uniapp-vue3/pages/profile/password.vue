<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        修改密码
      </text>

      <view class="header-space"></view>
    </view>

    <view class="form-section">
      <view class="form-item">
        <text class="form-label">
          当前密码
        </text>

        <view
          :class="[
            'password-input',
            { invalid: touched.currentPassword && currentPasswordError }
          ]"
        >
          <input
            v-model="form.currentPassword"
            class="input"
            password
            maxlength="72"
            placeholder="请输入当前密码"
            @blur="touched.currentPassword = true"
          />

        </view>

        <text
          v-if="touched.currentPassword && currentPasswordError"
          class="field-error"
        >
          {{ currentPasswordError }}
        </text>
      </view>

      <view class="form-divider"></view>

      <view class="form-item">
        <text class="form-label">
          新密码
        </text>

        <view
          :class="[
            'password-input',
            { invalid: touched.newPassword && newPasswordError }
          ]"
        >
          <input
            v-model="form.newPassword"
            class="input"
            password
            maxlength="72"
            placeholder="请输入8至72个字符"
            @blur="touched.newPassword = true"
          />

        </view>

        <view class="password-rules">
          <text
            :class="[
              'rule-item',
              { passed: newPasswordLengthValid }
            ]"
          >
            8至72个字符
          </text>
          <text
            :class="[
              'rule-item',
              { passed: newPasswordDifferent }
            ]"
          >
            与当前密码不同
          </text>
        </view>

        <text
          v-if="touched.newPassword && newPasswordError"
          class="field-error"
        >
          {{ newPasswordError }}
        </text>
      </view>

      <view class="form-divider"></view>

      <view class="form-item">
        <text class="form-label">
          确认新密码
        </text>

        <view
          :class="[
            'password-input',
            { invalid: touched.confirmPassword && confirmPasswordError }
          ]"
        >
          <input
            v-model="form.confirmPassword"
            class="input"
            password
            maxlength="72"
            placeholder="请再次输入新密码"
            @blur="touched.confirmPassword = true"
          />

        </view>

        <text
          v-if="touched.confirmPassword && confirmPasswordError"
          class="field-error"
        >
          {{ confirmPasswordError }}
        </text>
      </view>
    </view>

    <text class="password-tip">
      修改后请使用新密码登录。请勿使用过于简单的密码。
    </text>

    <button
      class="save-button"
      :disabled="submitting || !formValid"
      @click="changePassword"
    >
      {{ submitting ? '正在修改...' : '确认修改' }}
    </button>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { request } from '../../utils/request.js'

const submitting = ref(false)

const form = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const touched = reactive({
  currentPassword: false,
  newPassword: false,
  confirmPassword: false
})

const newPasswordLengthValid = computed(() =>
  form.newPassword.length >= 8 &&
  form.newPassword.length <= 72
)

const newPasswordDifferent = computed(() =>
  Boolean(form.currentPassword) &&
  Boolean(form.newPassword) &&
  form.newPassword !== form.currentPassword
)

const currentPasswordError = computed(() =>
  form.currentPassword ? '' : '请输入当前密码'
)

const newPasswordError = computed(() => {
  if (!form.newPassword) {
    return '请输入新密码'
  }

  if (!newPasswordLengthValid.value) {
    return '新密码长度必须是8至72个字符'
  }

  if (!newPasswordDifferent.value) {
    return '新密码不能与当前密码相同'
  }

  return ''
})

const confirmPasswordError = computed(() => {
  if (!form.confirmPassword) {
    return '请再次输入新密码'
  }

  if (form.confirmPassword !== form.newPassword) {
    return '两次输入的新密码不一致'
  }

  return ''
})

const formValid = computed(() =>
  !currentPasswordError.value &&
  !newPasswordError.value &&
  !confirmPasswordError.value
)

function validateForm() {
  touched.currentPassword = true
  touched.newPassword = true
  touched.confirmPassword = true

  return (
    currentPasswordError.value ||
    newPasswordError.value ||
    confirmPasswordError.value
  )
}

async function changePassword() {
  const validationMessage = validateForm()

  if (validationMessage) {
    uni.showToast({
      title: validationMessage,
      icon: 'none'
    })
    return
  }

  if (submitting.value) {
    return
  }

  uni.showModal({
    title: '确认修改',
    content: '确定要修改当前账号的登录密码吗？',
    confirmText: '确认修改',
    confirmColor: '#52775a',

    success: async (result) => {
      if (!result.confirm) {
        return
      }

      await submitPassword()
    }
  })
}

async function submitPassword() {
  submitting.value = true

  try {
    const response = await request({
      url: '/api/users/password',
      method: 'PUT',
      data: {
        currentPassword: form.currentPassword,
        newPassword: form.newPassword
      }
    })

    if (response.code !== 1) {
      throw new Error(
        response.msg || '密码修改失败'
      )
    }

    // 请求成功后清理页面中的密码，避免敏感数据继续保留。
    form.currentPassword = ''
    form.newPassword = ''
    form.confirmPassword = ''

    uni.showToast({
      title: '密码修改成功',
      icon: 'success'
    })

    setTimeout(() => {
      uni.navigateBack()
    }, 900)
  } catch (error) {
    const message =
      (error && (error.msg || error.message)) ||
      '密码修改失败，请重试'

    uni.showToast({
      title: message,
      icon: 'none'
    })
  } finally {
    submitting.value = false
  }
}

function goBack() {
  uni.navigateBack()
}
</script>

<style>
page {
  min-height: 100%;
  background: #f5f7f3;
}

.page {
  min-height: 100vh;
  box-sizing: border-box;
  padding: 36rpx 32rpx;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 42rpx;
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
  color: #496b51;
  font-size: 52rpx;
  line-height: 64rpx;
}

.page-title {
  color: #344239;
  font-size: 34rpx;
  font-weight: 600;
}

.form-section {
  overflow: hidden;
  padding: 0 28rpx;
  border: 1px solid #e4ebe1;
  border-radius: 20rpx;
  background: #ffffff;
}

.form-item {
  padding: 26rpx 0;
}

.form-label {
  display: block;
  margin-bottom: 18rpx;
  color: #3c4940;
  font-size: 26rpx;
}

.password-input {
  display: flex;
  height: 76rpx;
  align-items: center;
  border: 1px solid #dfe6dc;
  border-radius: 14rpx;
  background: #fafcf9;
  transition:
    border-color 0.16s ease,
    background-color 0.16s ease;
}

.password-input:focus-within {
  border-color: #a9c98f;
  background: #ffffff;
}

.password-input.invalid {
  border-color: #d7aaa1;
  background: #fffafa;
}

.input {
  height: 76rpx;
  min-width: 0;
  padding: 0 20rpx;
  flex: 1;
  color: #303d34;
  font-size: 27rpx;
}

.password-rules {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx 20rpx;
  margin-top: 12rpx;
}

.rule-item {
  position: relative;
  padding-left: 21rpx;
  color: #929d96;
  font-size: 20rpx;
}

.rule-item::before {
  position: absolute;
  top: 50%;
  left: 0;
  width: 10rpx;
  height: 10rpx;
  border-radius: 50%;
  background: #d8dfd5;
  content: '';
  transform: translateY(-50%);
}

.rule-item.passed {
  color: #617d55;
}

.rule-item.passed::before {
  background: #82a96f;
}

.field-error {
  display: block;
  margin-top: 10rpx;
  color: #956861;
  font-size: 20rpx;
}

.form-divider {
  height: 1px;
  background: #edf1eb;
}

.password-tip {
  display: block;
  margin: 20rpx 8rpx 0;
  color: #919a93;
  font-size: 22rpx;
  line-height: 34rpx;
}

.save-button {
  margin-top: 48rpx;
  border: none;
  border-radius: 16rpx;
  background: #668d6b;
  color: #ffffff;
  font-size: 28rpx;
  line-height: 86rpx;
}

.save-button::after {
  border: none;
}

.save-button[disabled] {
  background: #aebfaf;
  color: #ffffff;
}
</style>
