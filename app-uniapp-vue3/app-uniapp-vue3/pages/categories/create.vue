<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        新增分类
      </text>

      <view class="header-space"></view>
    </view>

    <view class="form-section">
      <view class="form-item">
        <text class="form-label">
          分类名称
        </text>

        <input
          v-model="name"
          class="form-input"
          type="text"
          maxlength="40"
          placeholder="例如：学习、宠物、兼职"
        />
      </view>

      <view class="divider"></view>

      <view class="form-item">
        <text class="form-label">
          收支类型
        </text>

        <view class="type-options">
          <view
            class="type-option"
            :class="{ active: type === 'EXPENSE' }"
            @click="type = 'EXPENSE'"
          >
            支出
          </view>

          <view
            class="type-option"
            :class="{ active: type === 'INCOME' }"
            @click="type = 'INCOME'"
          >
            收入
          </view>
        </view>
      </view>

      <view class="divider"></view>

      <view class="form-item">
        <text class="form-label">
          排序
        </text>

        <input
          v-model="sortOrder"
          class="form-input"
          type="number"
          maxlength="4"
          placeholder="请输入0至9999"
        />

        <text class="form-tip">
          数字越小，分类显示得越靠前
        </text>
      </view>
    </view>

    <button
      class="save-button"
      :disabled="submitting"
      @click="createCategory"
    >
      {{ submitting ? '正在保存...' : '保存分类' }}
    </button>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

const name = ref('')
const type = ref('EXPENSE')
const sortOrder = ref('0')
const submitting = ref(false)

function validateForm() {
  const categoryName = name.value.trim()

  if (!categoryName) {
    return '请输入分类名称'
  }

  if (categoryName.length > 40) {
    return '分类名称不能超过40个字符'
  }

  if (
    sortOrder.value === '' ||
    !/^\d+$/.test(String(sortOrder.value))
  ) {
    return '排序必须是0至9999的整数'
  }

  const order = Number(sortOrder.value)

  if (order < 0 || order > 9999) {
    return '排序必须是0至9999的整数'
  }

  return ''
}

async function createCategory() {
  const message = validateForm()

  if (message) {
    uni.showToast({
      title: message,
      icon: 'none'
    })
    return
  }

  if (submitting.value) {
    return
  }

  submitting.value = true

  try {
    const response = await request({
      url: '/api/categories',
      method: 'POST',
      data: {
        name: name.value.trim(),
        type: type.value,
        sortOrder: Number(sortOrder.value)
      }
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '分类创建失败'
      )
    }

    uni.showToast({
      title: '创建成功',
      icon: 'success'
    })

    setTimeout(() => {
      uni.navigateBack()
    }, 800)
  } catch (error) {
    const message =
      (error && (error.msg || error.message)) ||
      '分类创建失败，请重试'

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

onLoad((options) => {
  if (
    options.type === 'EXPENSE' ||
    options.type === 'INCOME'
  ) {
    type.value = options.type
  }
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
  border-radius: 18rpx;
  background: #ffffff;
}

.form-item {
  padding: 28rpx 0;
}

.form-label {
  display: block;
  margin-bottom: 18rpx;
  color: #3c4940;
  font-size: 27rpx;
}

.form-input {
  height: 78rpx;
  box-sizing: border-box;
  padding: 0 20rpx;
  border: 1px solid #dfe6dc;
  border-radius: 13rpx;
  background: #fafcf9;
  color: #303d34;
  font-size: 27rpx;
}

.type-options {
  display: flex;
  gap: 18rpx;
}

.type-option {
  padding: 18rpx 0;
  flex: 1;
  border: 1px solid #dfe6dc;
  border-radius: 13rpx;
  color: #7b867e;
  text-align: center;
  font-size: 26rpx;
}

.type-option.active {
  border-color: #77977b;
  background: #edf4eb;
  color: #416149;
}

.form-tip {
  display: block;
  margin-top: 12rpx;
  color: #929a94;
  font-size: 22rpx;
}

.divider {
  height: 1px;
  background: #edf1eb;
}

.save-button {
  margin-top: 44rpx;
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
