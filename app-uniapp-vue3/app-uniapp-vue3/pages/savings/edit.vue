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
          管理目标
        </text>

        <text class="page-subtitle">
          调整你的存钱计划
        </text>
      </view>
    </view>

    <view
      v-if="loading"
      class="state-card"
    >
      正在加载目标信息...
    </view>

    <view
      v-else-if="errorText"
      class="state-card"
    >
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadGoal"
      >
        重新加载
      </button>
    </view>

    <template v-else-if="goal">
      <view class="status-card">
        <view>
          <text class="status-label">
            当前状态
          </text>

          <text class="status-name">
            {{ statusLabel(goal.status) }}
          </text>
        </view>

        <text class="saved-text">
          已存 ¥{{ formatMoney(goal.savedAmount) }}
        </text>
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
            placeholder="请输入目标名称"
            placeholder-class="input-placeholder"
          />
        </view>

        <view class="form-item">
          <text class="form-label">
            目标金额
          </text>

          <view class="money-input">
            <text class="money-symbol">¥</text>

            <input
              v-model="form.targetAmount"
              class="money-value"
              type="digit"
              maxlength="13"
              placeholder="0.00"
              placeholder-class="input-placeholder"
            />
          </view>

          <text class="amount-tip">
            目标金额不能低于当前已存的
            ¥{{ formatMoney(goal.savedAmount) }}
          </text>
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
            placeholder="记录这个目标背后的想法"
            placeholder-class="input-placeholder"
          />

          <text class="word-count">
            {{ form.remark.length }}/500
          </text>
        </view>
      </view>

      <button
        class="save-button"
        :disabled="submitting"
        @click="saveGoal"
      >
        {{
          submitting
            ? '正在保存...'
            : '保存修改'
        }}
      </button>

      <view class="management-card">
        <text class="management-title">
          目标状态
        </text>

        <text class="management-description">
          暂停后会保留全部目标信息和存钱记录，但不能继续存入或取出。
        </text>

        <button
          v-if="goal.status !== 'COMPLETED'"
          class="status-button"
          :disabled="statusChanging"
          @click="changeGoalStatus"
        >
          {{
            statusChanging
              ? '正在处理...'
              : goal.status === 'ACTIVE'
                ? '暂停目标'
                : '恢复目标'
          }}
        </button>
      </view>

      <view class="danger-card">
        <text class="danger-title">
          删除目标
        </text>

        <text class="danger-description">
          删除后，这个目标将不再显示。请确认不再需要后操作。
        </text>

        <button
          class="delete-button"
          :disabled="deleting"
          @click="confirmDelete"
        >
          {{
            deleting
              ? '正在删除...'
              : '删除这个目标'
          }}
        </button>
      </view>
    </template>
  </view>
</template>

<script setup>
import {
  reactive,
  ref
} from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

const goalId = ref(null)
const goal = ref(null)

const loading = ref(false)
const submitting = ref(false)
const statusChanging = ref(false)
const deleting = ref(false)
const errorText = ref('')

const form = reactive({
  name: '',
  targetAmount: '',
  startDate: '',
  targetDate: '',
  remark: ''
})

/**
 * 接收详情页传递的目标ID。
 */
onLoad((options) => {
  const id = Number(options.id)

  if (
    !Number.isInteger(id) ||
    id <= 0
  ) {
    errorText.value = '目标参数不正确'
    return
  }

  goalId.value = id
  loadGoal()
})

/**
 * 查询目标详情并填充表单。
 */
async function loadGoal() {
  if (!goalId.value) {
    return
  }

  loading.value = true
  errorText.value = ''

  try {
    const response = await request({
      url: `/api/savings/goals/${goalId.value}`,
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '目标信息加载失败'
      )
    }

    goal.value = response.data
    fillForm(response.data)
  } catch (error) {
    errorText.value = getErrorMessage(
      error,
      '目标信息加载失败，请稍后重试'
    )
  } finally {
    loading.value = false
  }
}

/**
 * 将后端目标数据填写到编辑表单。
 */
function fillForm(data) {
  form.name = data.name || ''
  form.targetAmount =
    String(data.targetAmount || '')
  form.startDate = data.startDate || ''
  form.targetDate = data.targetDate || ''
  form.remark = data.remark || ''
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
 * 校验目标编辑表单。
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

  if (
    Number(amountText) <
    Number(goal.value.savedAmount || 0)
  ) {
    showMessage('目标金额不能低于当前已存金额')
    return false
  }

  if (!form.startDate || !form.targetDate) {
    showMessage('请选择完整的目标日期')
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
 * 保存目标基础信息。
 */
async function saveGoal() {
  if (
    submitting.value ||
    !validateForm()
  ) {
    return
  }

  submitting.value = true

  try {
    const updatedGoal = await updateGoal(
      goal.value.status
    )

    goal.value = updatedGoal
    fillForm(updatedGoal)

    uni.showToast({
      title: '修改已保存',
      icon: 'success'
    })
  } catch (error) {
    showMessage(
      getErrorMessage(
        error,
        '保存失败，请稍后重试'
      )
    )
  } finally {
    submitting.value = false
  }
}

/**
 * 暂停或恢复目标。
 */
function changeGoalStatus() {
  if (statusChanging.value) {
    return
  }

  const nextStatus =
    goal.value.status === 'ACTIVE'
      ? 'PAUSED'
      : 'ACTIVE'

  const actionText =
    nextStatus === 'PAUSED'
      ? '暂停'
      : '恢复'

  uni.showModal({
    title: `${actionText}目标`,
    content:
      nextStatus === 'PAUSED'
        ? '暂停后将不能继续存入或取出，确定暂停吗？'
        : '恢复后可以继续存入和取出，确定恢复吗？',
    success: async (result) => {
      if (!result.confirm) {
        return
      }

      statusChanging.value = true

      try {
        const updatedGoal =
          await updateGoal(nextStatus)

        goal.value = updatedGoal
        fillForm(updatedGoal)

        uni.showToast({
          title: `${actionText}成功`,
          icon: 'success'
        })
      } catch (error) {
        showMessage(
          getErrorMessage(
            error,
            `${actionText}失败，请稍后重试`
          )
        )
      } finally {
        statusChanging.value = false
      }
    }
  })
}

/**
 * 调用修改目标接口。
 *
 * 修改状态时也必须提交完整目标信息，
 * 因为后端修改接口要求这些字段全部存在。
 */
async function updateGoal(status) {
  if (!validateForm()) {
    throw new Error('请先检查目标信息')
  }

  const response = await request({
    url: `/api/savings/goals/${goalId.value}`,
    method: 'PUT',
    data: {
      name: form.name.trim(),
      targetAmount:
        String(form.targetAmount).trim(),
      startDate: form.startDate,
      targetDate: form.targetDate,
      status,
      remark:
        form.remark.trim() || null
    }
  })

  if (
    response.code !== 1 ||
    !response.data
  ) {
    throw new Error(
      response.msg || '目标修改失败'
    )
  }

  return response.data
}

/**
 * 二次确认后删除目标。
 */
function confirmDelete() {
  if (deleting.value) {
    return
  }

  uni.showModal({
    title: '删除目标',
    content:
      '删除后目标将不再显示，确定删除吗？',
    confirmText: '删除',
    confirmColor: '#c96d5a',
    success: async (result) => {
      if (!result.confirm) {
        return
      }

      await deleteGoal()
    }
  })
}

/**
 * 调用后端软删除目标接口。
 */
async function deleteGoal() {
  deleting.value = true

  try {
    const response = await request({
      url: `/api/savings/goals/${goalId.value}`,
      method: 'DELETE'
    })

    if (response.code !== 1) {
      throw new Error(
        response.msg || '目标删除失败'
      )
    }

    uni.showToast({
      title: '目标已删除',
      icon: 'success'
    })

    setTimeout(() => {
      uni.reLaunch({
        url: '/pages/savings/index'
      })
    }, 600)
  } catch (error) {
    showMessage(
      getErrorMessage(
        error,
        '删除失败，请稍后重试'
      )
    )
  } finally {
    deleting.value = false
  }
}

/**
 * 返回目标详情页。
 */
function goBack() {
  uni.navigateBack({
    delta: 1,
    fail: () => {
      uni.redirectTo({
        url:
          `/pages/savings/detail` +
          `?id=${goalId.value}`
      })
    }
  })
}

/**
 * 返回目标状态中文名称。
 */
function statusLabel(status) {
  return {
    ACTIVE: '进行中',
    PAUSED: '已暂停',
    COMPLETED: '已完成'
  }[status] || status
}

/**
 * 金额统一显示两位小数。
 */
function formatMoney(value) {
  const numberValue = Number(value || 0)

  return Number.isFinite(numberValue)
    ? numberValue.toFixed(2)
    : '0.00'
}

/**
 * 显示简单操作提示。
 */
function showMessage(message) {
  uni.showToast({
    title: message,
    icon: 'none'
  })
}

/**
 * 统一提取接口错误信息。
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
  margin-bottom: 30rpx;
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

.status-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 25rpx 28rpx;
  border-radius: 20rpx;
  background: #eaf4e6;
}

.status-label,
.status-name {
  display: block;
}

.status-label {
  color: #87948a;
  font-size: 21rpx;
}

.status-name {
  margin-top: 6rpx;
  color: #417553;
  font-size: 27rpx;
  font-weight: 700;
}

.saved-text {
  color: #417553;
  font-size: 25rpx;
  font-weight: 600;
}

.form-card,
.management-card,
.danger-card {
  margin-top: 22rpx;
  border: 1px solid #e4ece1;
  border-radius: 24rpx;
  background: #ffffff;
}

.form-card {
  padding: 8rpx 28rpx;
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

.amount-tip {
  display: block;
  margin-top: 11rpx;
  color: #929c94;
  font-size: 20rpx;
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
  height: 180rpx;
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

.save-button {
  margin-top: 28rpx;
  border: none;
  border-radius: 18rpx;
  background: #76a87e;
  color: #ffffff;
  font-size: 27rpx;
  font-weight: 600;
  line-height: 90rpx;
}

.save-button::after {
  border: none;
}

.management-card,
.danger-card {
  padding: 28rpx;
}

.management-title,
.danger-title {
  display: block;
  font-size: 27rpx;
  font-weight: 700;
}

.management-title {
  color: #506957;
}

.danger-title {
  color: #ad604f;
}

.management-description,
.danger-description {
  display: block;
  margin-top: 10rpx;
  color: #8d988f;
  font-size: 22rpx;
  line-height: 1.6;
}

.status-button,
.delete-button {
  width: 100%;
  margin-top: 22rpx;
  border-radius: 16rpx;
  background: #ffffff;
  font-size: 24rpx;
  line-height: 76rpx;
}

.status-button {
  border: 1px solid #d8e5d5;
  color: #417553;
}

.delete-button {
  border: 1px solid #efd4ce;
  color: #bd6654;
}

.status-button::after,
.delete-button::after {
  border: none;
}

.danger-card {
  border-color: #f0ddd8;
  background: #fffdfc;
}

.state-card {
  padding: 70rpx 28rpx;
  border: 1px dashed #dbe7d9;
  border-radius: 22rpx;
  background: #ffffff;
  color: #8a968d;
  text-align: center;
}

.retry-button {
  margin: 24rpx auto 0;
  border: 1px solid #d7e5d5;
  border-radius: 14rpx;
  background: #ffffff;
  color: #417553;
  font-size: 23rpx;
}

.retry-button::after {
  border: none;
}

button[disabled] {
  opacity: 0.65;
}
</style>
