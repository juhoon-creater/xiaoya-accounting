<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        智能消费分析
      </text>

      <view class="header-space"></view>
    </view>

    <view class="generate-section">
      <picker
        mode="date"
        fields="month"
        :value="month"
        @change="onMonthChange"
      >
        <view class="month-row">
          <text class="month-label">
            分析月份
          </text>

          <text class="month-value">
            {{ formatMonth(month) }}　›
          </text>
        </view>
      </picker>
      <button
        class="generate-button"
        :disabled="generating"
        @click="confirmGenerate"
      >
        {{
          generating
            ? '正在分析...'
            : '生成本月分析'
        }}
      </button>
      <button
        class="more-report-button"
        :disabled="generating"
        @click="openCreateReportPage"
      >
        目标分析 / 综合分析
      </button>

      <text class="generate-tip">
        系统会结合账单、预算和消费心情生成建议
      </text>
    </view>

    <view class="list-heading">
      <text class="list-title">
        历史报告
      </text>

      <text class="report-count">
        共 {{ total }} 份
      </text>
    </view>

    <view v-if="loading" class="state">
      正在加载报告...
    </view>

    <view v-else-if="errorText" class="state">
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadReports"
      >
        重新加载
      </button>
    </view>

    <view
      v-else-if="reports.length === 0"
      class="empty-state"
    >
      <text class="empty-title">
        这个月还没有分析报告
      </text>

      <text class="empty-description">
        点击上方按钮生成第一份报告
      </text>
    </view>

    <view v-else class="report-list">
      <view
        v-for="item in reports"
        :key="item.id"
        class="report-card"
        @click="openReportDetail(item.id)"
      >
        <view class="report-header">
          <view>
            <text class="report-type">
              {{ reportTypeText(item.reportType) }}
            </text>

            <text class="report-time">
              {{ formatDateTime(item.createdAt) }}
            </text>
          </view>

          <text
            :class="[
              'risk-tag',
              riskClass(item.riskLevel)
            ]"
          >
            {{ riskText(item.riskLevel) }}
          </text>
        </view>

        <text class="analysis-content">
          {{ item.analysisContent }}
        </text>

        <view
          v-if="
            item.suggestions &&
            item.suggestions.length
          "
          class="suggestion-section"
        >
          <text class="suggestion-title">
            建议
          </text>

          <text
            v-for="(suggestion, index) in
              item.suggestions.slice(0, 2)"
            :key="index"
            class="suggestion-item"
          >
            {{ index + 1 }}. {{ suggestion.content }}
          </text>
        </view>

        <view class="detail-entry">
          <text>查看完整报告</text>
          <text>›</text>
        </view>
        </view>
      </view>

    <button
      v-if="
        reports.length > 0 &&
        reports.length < total
      "
      class="load-more-button"
      :disabled="loadingMore"
      @click="loadMore"
    >
      {{
        loadingMore
          ? '加载中...'
          : '加载更多'
      }}
    </button>
  </view>
</template>
<script setup>
import { ref } from 'vue'
import {
  onLoad,
  onShow
} from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

function getCurrentMonth() {
  const now = new Date()
  const monthNumber = String(
    now.getMonth() + 1
  ).padStart(2, '0')

  return `${now.getFullYear()}-${monthNumber}`
}

const month = ref(getCurrentMonth())
const reports = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = 20

const loading = ref(false)
const loadingMore = ref(false)
const generating = ref(false)
const errorText = ref('')

// 网络失败后重试时继续使用同一个requestId，避免重复生成报告。
const pendingRequestId = ref('')
function openCreateReportPage() {
  uni.navigateTo({
    url:
      '/pages/reports/create' +
      `?month=${month.value}`
  })
}
function openReportDetail(reportId) {
  uni.navigateTo({
    url: `/pages/reports/detail?id=${reportId}`
  })
}

async function loadReports(reset = true) {
  if (reset) {
    loading.value = true
    errorText.value = ''
  } else {
    loadingMore.value = true
  }

  const requestedPage =
    reset
      ? 1
      : currentPage.value + 1

  try {
    const response = await request({
      url:
        '/api/ai/reports' +
        `?page=${requestedPage}` +
        `&pageSize=${pageSize}`,
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '报告加载失败'
      )
    }

    const rows = Array.isArray(
      response.data.rows
    )
      ? response.data.rows
      : []

    if (reset) {
      reports.value = rows
      currentPage.value = 1
    } else {
      reports.value.push(...rows)
      currentPage.value = requestedPage
    }

    total.value = Number(
      response.data.total || 0
    )
  } catch (error) {
    const message = getErrorMessage(
      error,
      '报告加载失败，请稍后重试'
    )

    if (reset) {
      errorText.value = message
    } else {
      showToast(message)
    }
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}
function reportTypeText(type) {
  return {
    MONTHLY_CONSUMPTION: '月度消费分析',
    SAVINGS_GOAL: '存钱目标分析',
    COMPREHENSIVE: '综合财务分析'
  }[type] || '智能分析'
}
function confirmGenerate() {
  uni.showModal({
    title: '生成分析报告',
    content:
      `将分析${formatMonth(month.value)}的` +
      '账单、预算和消费心情，是否继续？',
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
  if (generating.value) {
    return
  }

  if (!pendingRequestId.value) {
    pendingRequestId.value = createRequestId()
  }

  generating.value = true

  try {
    const response = await request({
      url: '/api/ai/reports',
      method: 'POST',
      data: {
        requestId: pendingRequestId.value,
        reportType: 'MONTHLY_CONSUMPTION',
        month: month.value,
        savingsGoalId: null
      }
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '分析报告生成失败'
      )
    }

    // 成功后当前requestId任务已经结束。
    pendingRequestId.value = ''

    uni.showToast({
      title: '分析完成',
      icon: 'success'
    })

    await loadReports(true)
  } catch (error) {
    showToast(
      getErrorMessage(
        error,
        '分析报告生成失败，请重试'
      )
    )
  } finally {
    generating.value = false
  }
}

function onMonthChange(event) {
  month.value = event.detail.value
  pendingRequestId.value = ''
  loadReports(true)
}

function loadMore() {
  if (
    loadingMore.value ||
    reports.value.length >= total.value
  ) {
    return
  }

  loadReports(false)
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

function formatDateTime(value) {
  if (!value) {
    return ''
  }

  return value
    .replace('T', ' ')
    .substring(0, 16)
}

function riskText(level) {
  return {
    LOW: '状态良好',
    MEDIUM: '需要留意',
    HIGH: '建议调整'
  }[level] || '待评估'
}

function riskClass(level) {
  return {
    LOW: 'low-risk',
    MEDIUM: 'medium-risk',
    HIGH: 'high-risk'
  }[level] || ''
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
})

onShow(() => {
  loadReports(true)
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

.generate-section {
  padding: 26rpx;
  border: 1px solid #e1e8df;
  border-radius: 16rpx;
  background: #ffffff;
}

.month-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 22rpx;
  border-bottom: 1px solid #edf1eb;
}

.month-label,
.month-value {
  color: #435148;
  font-size: 26rpx;
}

.month-value {
  color: #617b66;
}

.generate-button {
  margin-top: 24rpx;
  border: none;
  border-radius: 13rpx;
  background: #668d6b;
  color: #ffffff;
  font-size: 27rpx;
  line-height: 82rpx;
}

.generate-button::after,
.retry-button::after,
.load-more-button::after {
  border: none;
}

.generate-button[disabled] {
  background: #aebfaf;
  color: #ffffff;
}

.generate-tip {
  display: block;
  margin-top: 14rpx;
  color: #929a94;
  font-size: 21rpx;
  text-align: center;
}

.list-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 38rpx 6rpx 16rpx;
}

.list-title {
  color: #344239;
  font-size: 29rpx;
  font-weight: 600;
}

.report-count {
  color: #929a94;
  font-size: 22rpx;
}

.report-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.report-card {
  padding: 26rpx;
  border: 1px solid #e1e8df;
  border-radius: 16rpx;
  background: #ffffff;
}

.report-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.report-type,
.report-time {
  display: block;
}

.report-type {
  color: #344239;
  font-size: 28rpx;
  font-weight: 600;
}

.report-time {
  margin-top: 7rpx;
  color: #9aa19c;
  font-size: 21rpx;
}

.risk-tag {
  padding: 7rpx 14rpx;
  border-radius: 8rpx;
  font-size: 21rpx;
}

.low-risk {
  background: #eaf4e7;
  color: #4f7855;
}

.medium-risk {
  background: #fff3dc;
  color: #9a7038;
}

.high-risk {
  background: #f8e8e5;
  color: #ad5d54;
}

.analysis-content {
  display: -webkit-box;
  margin-top: 22rpx;
  overflow: hidden;
  color: #536057;
  font-size: 24rpx;
  line-height: 38rpx;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 4;
}

.suggestion-section {
  margin-top: 20rpx;
  padding-top: 18rpx;
  border-top: 1px solid #edf1eb;
}

.suggestion-title,
.suggestion-item {
  display: block;
}

.suggestion-title {
  color: #657269;
  font-size: 23rpx;
  font-weight: 600;
}

.suggestion-item {
  margin-top: 10rpx;
  color: #78827b;
  font-size: 22rpx;
  line-height: 34rpx;
}

.state,
.empty-state {
  padding: 70rpx 20rpx;
  color: #8a968d;
  text-align: center;
  font-size: 24rpx;
}

.empty-title,
.empty-description {
  display: block;
}

.empty-title {
  color: #607066;
  font-size: 26rpx;
}

.empty-description {
  margin-top: 10rpx;
  color: #9aa19c;
  font-size: 22rpx;
}

.retry-button,
.load-more-button {
  margin: 24rpx auto 0;
  border: 1px solid #d5e1d2;
  border-radius: 12rpx;
  background: #ffffff;
  color: #52775a;
  font-size: 24rpx;
  line-height: 72rpx;
}

.load-more-button {
  width: 100%;
}
.report-card:active {
  background: #f9fbf8;
}

.detail-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20rpx;
  padding-top: 18rpx;
  border-top: 1px solid #edf1eb;
  color: #66806d;
  font-size: 23rpx;
}
.more-report-button {
  margin-top: 14rpx;
  border: 1px solid #cadbc7;
  border-radius: 13rpx;
  background: #ffffff;
  color: #52775a;
  font-size: 25rpx;
  line-height: 76rpx;
}

.more-report-button::after {
  border: none;
}
</style>
