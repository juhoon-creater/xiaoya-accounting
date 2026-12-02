<template>
  <view class="page">
    <view class="top-bar">
      <view
        class="back-button"
        @click="goBack"
      >
        ‹
      </view>

      <view class="top-copy">
        <text class="page-title">
          新建存钱目标
        </text>

        <text class="page-subtitle">
          给想实现的事情定一个小计划
        </text>
      </view>
    </view>

    <view class="form-card">
      <view class="form-item">
        <text class="form-label">
          目标名称
        </text>

        <input
          v-model="form.name"
          class="form-input"
          maxlength="100"
          placeholder="例如：购买电脑"
          placeholder-class="input-placeholder"
        />
      </view>

      <view class="form-item">
        <text class="form-label">
          目标金额
        </text>

        <view class="money-input">
          <text class="money-symbol">
            ¥
          </text>

          <input
            v-model="form.targetAmount"
            class="money-value"
            type="digit"
            maxlength="13"
            placeholder="0.00"
            placeholder-class="input-placeholder"
          />
        </view>
      </view>

      <view class="form-item">
        <text class="form-label">
          开始日期
        </text>

        <picker
          mode="date"
          :value="form.startDate"
          @change="changeStartDate"
        >
          <view class="date-picker">
            <text>{{ form.startDate }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>

      <view class="form-item">
        <text class="form-label">
          计划完成日期
        </text>

        <picker
          mode="date"
          :value="form.targetDate"
          :start="form.startDate"
          @change="changeTargetDate"
        >
          <view class="date-picker">
            <text>{{ form.targetDate }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>

      <view class="form-item last-item">
        <view class="label-row">
          <text class="form-label">
            目标备注
          </text>

          <text class="optional-text">
            选填
          </text>
        </view>

        <textarea
          v-model="form.remark"
          class="remark-input"
          maxlength="500"
          placeholder="记录一下为什么想实现这个目标吧"
          placeholder-class="input-placeholder"
        />

        <text class="word-count">
          {{ form.remark.length }}/500
        </text>
      </view>
    </view>

    <view class="tip-card">
      <text class="tip-icon">🌱</text>

      <view class="tip-content">
        <text class="tip-title">
          小芽建议
        </text>

        <text class="tip-text">
          目标金额和完成时间越明确，后面计算出的每周存钱建议就越准确。
        </text>
      </view>
    </view>

    <button
      class="save-button"
      :disabled="submitting"
      @click="submitGoal"
    >
      {{
        submitting
          ? '正在创建...'
          : '创建目标'
      }}
    </button>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { request } from '../../utils/request.js'

const submitting = ref(false)

const form = reactive({
  name: '',
  targetAmount: '',
  startDate: getToday(),
  targetDate: getDefaultTargetDate(),
  remark: ''
})

/**
 * 获取当前本地日期。
 */
function getToday() {
  return formatDate(new Date())
}

/**
 * 默认将目标日期设置为三个月后。
 */
function getDefaultTargetDate() {
  const date = new Date()
  date.setMonth(date.getMonth() + 3)

  return formatDate(date)
}

/**
 * 将日期格式化为后端需要的 YYYY-MM-DD。
 */
function formatDate(date) {
  const year = date.getFullYear()
  const month = String(
    date.getMonth() + 1
  ).padStart(2, '0')
  const day = String(
    date.getDate()
  ).padStart(2, '0')

  return `${year}-${month}-${day}`
}

/**
 * 修改开始日期。
 */
function changeStartDate(event) {
  form.startDate = event.detail.value

  if (form.targetDate < form.startDate) {
    form.targetDate = form.startDate
  }
}

/**
 * 修改计划完成日期。
 */
function changeTargetDate(event) {
  form.targetDate = event.detail.value
}

/**
 * 返回目标列表。
 */
function goBack() {
  uni.navigateBack({
    delta: 1,
    fail: () => {
      uni.redirectTo({
        url: '/pages/savings/index'
      })
    }
  })
}

/**
 * 校验用户填写的目标信息。
 */
function validateForm() {
  const name = form.name.trim()
  const amountText =
    String(form.targetAmount).trim()
  const amountPattern =
    /^(0|[1-9][0-9]{0,9})(\.[0-9]{1,2})?$/

  if (!name) {
    showMessage('请填写目标名称')
    return false
  }

  if (name.length > 100) {
    showMessage('目标名称不能超过100个字符')
    return false
  }

  if (
    !amountPattern.test(amountText) ||
    Number(amountText) <= 0
  ) {
    showMessage('请输入正确的目标金额')
    return false
  }

  if (!form.startDate) {
    showMessage('请选择开始日期')
    return false
  }

  if (!form.targetDate) {
    showMessage('请选择计划完成日期')
    return false
  }

  if (form.targetDate < form.startDate) {
    showMessage('完成日期不能早于开始日期')
    return false
  }

  if (form.remark.trim().length > 500) {
    showMessage('备注不能超过500个字符')
    return false
  }

  return true
}

/**
 * 调用后端接口创建存钱目标。
 */
async function submitGoal() {
  if (
    submitting.value ||
    !validateForm()
  ) {
    return
  }

  submitting.value = true

  try {
    const response = await request({
      url: '/api/savings/goals',
      method: 'POST',
      data: {
        name: form.name.trim(),
        targetAmount:
          String(form.targetAmount).trim(),
        startDate: form.startDate,
        targetDate: form.targetDate,
        remark:
          form.remark.trim() || null
      }
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '创建目标失败'
      )
    }

    uni.showToast({
      title: '目标创建成功',
      icon: 'success'
    })

    setTimeout(() => {
      goBack()
    }, 600)
  } catch (error) {
    showMessage(
      getErrorMessage(
        error,
        '创建目标失败，请稍后重试'
      )
    )
  } finally {
    submitting.value = false
  }
}

/**
 * 显示操作提示。
 */
function showMessage(message) {
  uni.showToast({
    title: message,
    icon: 'none'
  })
}

/**
 * 统一获取接口错误信息。
 */
function getErrorMessage(error, fallback) {
  return (
    error &&
    (
      error.msg ||
      error.message ||
      error.errorMessage
    )
  ) || fallback
}
</script>

<style>
page {
  min-height: 100%;
  background: #f7faf4;
}

.page {
  min-height: 100vh;
  box-sizing: border-box;
  padding:
    38rpx 34rpx
    calc(50rpx + env(safe-area-inset-bottom));
}

.top-bar {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-bottom: 32rpx;
}

.back-button {
  display: flex;
  width: 74rpx;
  height: 74rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border: 1px solid #e0e9dd;
  border-radius: 22rpx;
  background: #ffffff;
  color: #417553;
  font-size: 52rpx;
  line-height: 1;
}

.top-copy {
  display: flex;
  flex-direction: column;
  gap: 5rpx;
}

.page-title {
  color: #315c42;
  font-size: 37rpx;
  font-weight: 700;
}

.page-subtitle {
  color: #8a968d;
  font-size: 22rpx;
}

.form-card {
  padding: 8rpx 28rpx;
  border: 1px solid #e4ece1;
  border-radius: 24rpx;
  background: #ffffff;
}

.form-item {
  padding: 28rpx 0;
  border-bottom: 1px solid #edf2eb;
}

.last-item {
  border-bottom: none;
}

.form-label {
  display: block;
  margin-bottom: 17rpx;
  color: #506957;
  font-size: 25rpx;
  font-weight: 600;
}

.form-input,
.money-input,
.date-picker {
  box-sizing: border-box;
  min-height: 82rpx;
  border-radius: 15rpx;
  background: #f7faf5;
}

.form-input {
  width: 100%;
  padding: 0 22rpx;
  color: #374b3d;
  font-size: 27rpx;
}

.money-input {
  display: flex;
  align-items: center;
  padding: 0 22rpx;
}

.money-symbol {
  margin-right: 12rpx;
  color: #417553;
  font-size: 32rpx;
  font-weight: 700;
}

.money-value {
  min-width: 0;
  flex: 1;
  color: #374b3d;
  font-size: 30rpx;
  font-weight: 600;
}

.date-picker {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 22rpx;
  color: #526458;
  font-size: 26rpx;
}

.picker-arrow {
  color: #94a298;
  font-size: 38rpx;
}

.label-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.optional-text {
  color: #a0aaa2;
  font-size: 21rpx;
}

.remark-input {
  width: 100%;
  height: 190rpx;
  box-sizing: border-box;
  padding: 20rpx 22rpx;
  border-radius: 15rpx;
  background: #f7faf5;
  color: #374b3d;
  font-size: 25rpx;
  line-height: 1.6;
}

.word-count {
  display: block;
  margin-top: 10rpx;
  color: #a0aaa2;
  text-align: right;
  font-size: 20rpx;
}

.input-placeholder {
  color: #b0b8b1;
}

.tip-card {
  display: flex;
  gap: 18rpx;
  margin-top: 24rpx;
  padding: 24rpx;
  border-radius: 20rpx;
  background: #edf6e9;
}

.tip-icon {
  flex-shrink: 0;
  font-size: 34rpx;
}

.tip-content {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.tip-title {
  color: #417553;
  font-size: 24rpx;
  font-weight: 600;
}

.tip-text {
  color: #718075;
  font-size: 22rpx;
  line-height: 1.6;
}

.save-button {
  margin-top: 34rpx;
  border: none;
  border-radius: 18rpx;
  background: #76a87e;
  color: #ffffff;
  font-size: 27rpx;
  font-weight: 600;
  line-height: 92rpx;
}

.save-button::after {
  border: none;
}

.save-button[disabled] {
  background: #b7cbb9;
  color: #ffffff;
}
</style>
