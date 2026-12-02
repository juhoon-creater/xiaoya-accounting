<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        生成分析报告
      </text>

      <view class="header-space"></view>
    </view>

    <view class="type-section">
      <view
        class="type-item"
        :class="{
          active: reportType === 'SAVINGS_GOAL'
        }"
        @click="selectReportType('SAVINGS_GOAL')"
      >
        <text class="type-name">
          存钱目标分析
        </text>

        <text class="type-description">
          分析目标进度和后续存钱压力
        </text>
      </view>

      <view
        class="type-item"
        :class="{
          active: reportType === 'COMPREHENSIVE'
        }"
        @click="selectReportType('COMPREHENSIVE')"
      >
        <text class="type-name">
          综合财务分析
        </text>

        <text class="type-description">
          结合消费、预算和存钱目标分析
        </text>
      </view>
    </view>

    <view class="form-section">
      <picker
        v-if="reportType === 'COMPREHENSIVE'"
        mode="date"
        fields="month"
        :value="month"
        @change="onMonthChange"
      >
        <view class="form-row">
          <text class="form-label">
            分析月份
          </text>

          <text class="form-value">
            {{ formatMonth(month) }}　›
          </text>
        </view>
      </picker>

      <view
        v-if="reportType === 'COMPREHENSIVE'"
        class="divider"
      ></view>

      <picker
        v-if="goals.length"
        mode="selector"
        :range="goals"
        range-key="name"
        :value="goalIndex"
        @change="onGoalChange"
      >
        <view class="form-row">
          <text class="form-label">
            存钱目标
          </text>

          <view class="goal-value">
            <text class="goal-name">
              {{ selectedGoal?.name }}
            </text>

            <text>›</text>
          </view>
        </view>
      </picker>

      <view v-else class="form-row">
        <text class="form-label">
          存钱目标
        </text>

        <text class="empty-value">
          {{
            loadingGoals
              ? '正在加载...'
              : '暂无可用目标'
          }}
        </text>
      </view>
    </view>

    <view
      v-if="selectedGoal"
      class="goal-summary"
    >
      <view class="goal-heading">
        <text class="goal-title">
          {{ selectedGoal.name }}
        </text>

        <text class="goal-status">
          {{ statusText(selectedGoal.status) }}
        </text>
      </view>

      <view class="amount-row">
        <text>
          已存 ¥{{ formatMoney(selectedGoal.savedAmount) }}
        </text>

        <text>
          目标 ¥{{ formatMoney(selectedGoal.targetAmount) }}
        </text>
      </view>

      <view class="progress-track">
        <view
          class="progress-fill"
          :style="{
            width: progressWidth(
              selectedGoal.progressRatio
            )
          }"
        ></view>
      </view>
    </view>

    <view class="explanation">
      <text class="explanation-title">
        {{ explanationTitle }}
      </text>

      <text class="explanation-content">
        {{ explanationContent }}
      </text>
    </view>

    <button
      class="generate-button"
      :disabled="
        generating ||
        loadingGoals ||
        !selectedGoal
      "
      @click="confirmGenerate"
    >
      {{
        generating
          ? '正在分析...'
          : '生成报告'
      }}
    </button>
  </view>
</template>

<script setup>
import {
  computed,
  ref
} from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

function getCurrentMonth() {
  const now = new Date()
  const monthNumber = String(
    now.getMonth() + 1
  ).padStart(2, '0')

  return `${now.getFullYear()}-${monthNumber}`
}

const reportType = ref('SAVINGS_GOAL')
const month = ref(getCurrentMonth())

const goals = ref([])
const goalIndex = ref(0)
const loadingGoals = ref(false)
const generating = ref(false)

// 网络失败后重试继续使用相同ID，避免重复生成。
const pendingRequestId = ref('')

const selectedGoal = computed(() => {
  return goals.value[goalIndex.value] || null
})

const explanationTitle = computed(() => {
  return reportType.value === 'SAVINGS_GOAL'
    ? '这份报告会分析什么？'
    : '综合报告会分析什么？'
})

const explanationContent = computed(() => {
  if (reportType.value === 'SAVINGS_GOAL') {
    return (
      '系统会比较目标金额、当前已存金额、' +
      '剩余时间和建议存款速度，判断目标是否容易按时完成。'
    )
  }

  return (
    '系统会同时分析当月收支、预算使用、消费心情，' +
    '以及所选存钱目标的进度，并给出综合调整建议。'
  )
})

async function loadGoals() {
  loadingGoals.value = true

  try {
    const response = await request({
      url:
        '/api/savings/goals' +
        '?page=1&pageSize=100',
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '存钱目标加载失败'
      )
    }

    goals.value = Array.isArray(
      response.data.rows
    )
      ? response.data.rows
      : []

    goalIndex.value = 0
  } catch (error) {
    goals.value = []

    showToast(
      getErrorMessage(
        error,
        '存钱目标加载失败'
      )
    )
  } finally {
    loadingGoals.value = false
  }
}

function selectReportType(type) {
  if (
    reportType.value === type ||
    generating.value
  ) {
    return
  }

  reportType.value = type
  pendingRequestId.value = ''
}

function onMonthChange(event) {
  month.value = event.detail.value
  pendingRequestId.value = ''
}

function onGoalChange(event) {
  goalIndex.value = Number(event.detail.value)
  pendingRequestId.value = ''
}

function confirmGenerate() {
  if (!selectedGoal.value) {
    showToast('请先选择存钱目标')
    return
  }

  const content =
    reportType.value === 'SAVINGS_GOAL'
      ? `将分析“${selectedGoal.value.name}”的存钱进度，是否继续？`
      : (
          `将结合${formatMonth(month.value)}的财务数据和` +
          `“${selectedGoal.value.name}”进行分析，是否继续？`
        )

  uni.showModal({
    title: '生成分析报告',
    content,
    confirmText: '开始分析',
    confirmColor: '#52775a',

    success: (result) => {
      if (result.confirm) {
        generateReport()
      }
    }
  })
}

async function generateReport() {
  if (
    generating.value ||
    !selectedGoal.value
  ) {
    return
  }

  if (!pendingRequestId.value) {
    pendingRequestId.value =
      createRequestId()
  }

  generating.value = true

  try {
    const response = await request({
      url: '/api/ai/reports',
      method: 'POST',
      data: {
        requestId: pendingRequestId.value,
        reportType: reportType.value,

        // 只有综合报告需要月份。
        month:
          reportType.value === 'COMPREHENSIVE'
            ? month.value
            : null,

        savingsGoalId: selectedGoal.value.id
      }
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '报告生成失败'
      )
    }

    pendingRequestId.value = ''

    uni.showToast({
      title: '分析完成',
      icon: 'success'
    })

    // 生成成功后直接打开完整报告。
    setTimeout(() => {
      uni.redirectTo({
        url:
          `/pages/reports/detail` +
          `?id=${response.data.id}`
      })
    }, 600)
  } catch (error) {
    showToast(
      getErrorMessage(
        error,
        '报告生成失败，请重试'
      )
    )
  } finally {
    generating.value = false
  }
}

function createRequestId() {
  if (
    globalThis.crypto &&
    typeof globalThis.crypto.randomUUID ===
      'function'
  ) {
    return globalThis.crypto.randomUUID()
  }

  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'
    .replace(/[xy]/g, (character) => {
      const randomValue =
        Math.floor(Math.random() * 16)

      const value =
        character === 'x'
          ? randomValue
          : (randomValue & 0x3) | 0x8

      return value.toString(16)
    })
}

function formatMonth(value) {
  if (!value || !value.includes('-')) {
    return value || ''
  }

  const [year, monthNumber] = value.split('-')

  return `${year}年${Number(monthNumber)}月`
}

function formatMoney(value) {
  const numberValue = Number(value || 0)

  return Number.isFinite(numberValue)
    ? numberValue.toFixed(2)
    : '0.00'
}

function progressWidth(value) {
  const percent =
    Number(value || 0) * 100

  return `${Math.min(
    100,
    Math.max(0, percent)
  )}%`
}

function statusText(status) {
  return {
    ACTIVE: '进行中',
    PAUSED: '已暂停',
    COMPLETED: '已完成'
  }[status] || status
}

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

function showToast(message) {
  uni.showToast({
    title: message,
    icon: 'none'
  })
}

function goBack() {
  uni.navigateBack()
}

onLoad((options) => {
  if (
    options.month &&
    /^\d{4}-(0[1-9]|1[0-2])$/.test(
      options.month
    )
  ) {
    month.value = options.month
  }

  loadGoals()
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
  padding: 36rpx 32rpx 60rpx;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 36rpx;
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

.type-section {
  display: flex;
  gap: 14rpx;
}

.type-item {
  min-width: 0;
  padding: 22rpx;
  flex: 1;
  border: 1px solid #e0e7de;
  border-radius: 14rpx;
  background: #ffffff;
}

.type-item.active {
  border-color: #83a387;
  background: #edf5eb;
}

.type-name,
.type-description {
  display: block;
}

.type-name {
  color: #344239;
  font-size: 25rpx;
  font-weight: 600;
}

.type-description {
  margin-top: 9rpx;
  color: #8e9890;
  font-size: 20rpx;
  line-height: 30rpx;
}

.form-section {
  margin-top: 24rpx;
  padding: 0 26rpx;
  border: 1px solid #e1e8df;
  border-radius: 16rpx;
  background: #ffffff;
}

.form-row {
  display: flex;
  min-height: 94rpx;
  align-items: center;
  justify-content: space-between;
}

.form-label {
  color: #435148;
  font-size: 26rpx;
}

.form-value,
.goal-value {
  color: #617b66;
  font-size: 24rpx;
}

.goal-value {
  display: flex;
  min-width: 0;
  max-width: 390rpx;
  align-items: center;
  gap: 10rpx;
}

.goal-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.empty-value {
  color: #9aa19c;
  font-size: 23rpx;
}

.divider {
  height: 1px;
  background: #edf1eb;
}

.goal-summary,
.explanation {
  margin-top: 22rpx;
  padding: 24rpx;
  border: 1px solid #e1e8df;
  border-radius: 15rpx;
  background: #ffffff;
}

.goal-heading,
.amount-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.goal-title {
  color: #344239;
  font-size: 27rpx;
  font-weight: 600;
}

.goal-status {
  color: #68806d;
  font-size: 22rpx;
}

.amount-row {
  margin-top: 18rpx;
  color: #68756c;
  font-size: 23rpx;
}

.progress-track {
  height: 12rpx;
  margin-top: 18rpx;
  overflow: hidden;
  border-radius: 6rpx;
  background: #eaf0e8;
}

.progress-fill {
  height: 100%;
  border-radius: 6rpx;
  background: #82ae86;
}

.explanation-title,
.explanation-content {
  display: block;
}

.explanation-title {
  color: #536057;
  font-size: 25rpx;
  font-weight: 600;
}

.explanation-content {
  margin-top: 12rpx;
  color: #7f8982;
  font-size: 22rpx;
  line-height: 36rpx;
}

.generate-button {
  margin-top: 30rpx;
  border: none;
  border-radius: 14rpx;
  background: #668d6b;
  color: #ffffff;
  font-size: 28rpx;
  line-height: 86rpx;
}

.generate-button::after {
  border: none;
}

.generate-button[disabled] {
  background: #aebfaf;
  color: #ffffff;
}
</style>
