<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        分析报告
      </text>

      <view class="header-space"></view>
    </view>

    <view v-if="loading" class="state">
      正在加载报告...
    </view>

    <view v-else-if="errorText" class="state">
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadReport"
      >
        重新加载
      </button>
    </view>

    <template v-else-if="report">
      <view class="report-summary">
        <view class="summary-header">
          <view>
            <text class="report-type">
              {{ reportTypeText(report.reportType) }}
            </text>

            <text class="report-period">
              {{ reportPeriod }}
            </text>
          </view>

          <text
            :class="[
              'risk-tag',
              riskClass(report.riskLevel)
            ]"
          >
            {{ riskText(report.riskLevel) }}
          </text>
        </view>

        <text class="created-time">
          生成于 {{ formatDateTime(report.createdAt) }}
        </text>
      </view>

      <view class="content-section">
        <text class="section-title">
          分析结果
        </text>

        <text class="analysis-content">
          {{ report.analysisContent }}
        </text>
      </view>

      <view class="content-section">
        <text class="section-title">
          行动建议
        </text>

        <view
          v-if="
            report.suggestions &&
            report.suggestions.length
          "
          class="suggestion-list"
        >
          <view
            v-for="(item, index) in
              report.suggestions"
            :key="index"
            class="suggestion-item"
          >
            <view class="suggestion-heading">
              <text class="suggestion-number">
                {{ index + 1 }}
              </text>

              <text
                :class="[
                  'priority-tag',
                  priorityClass(item.priority)
                ]"
              >
                {{ priorityText(item.priority) }}
              </text>
            </view>

            <text class="suggestion-content">
              {{ item.content }}
            </text>
          </view>
        </view>

        <text v-else class="empty-suggestion">
          暂无具体建议
        </text>
      </view>

      <view class="report-info">
        <view class="info-row">
          <text class="info-label">
            分析模型
          </text>

          <text class="info-value">
            {{ report.modelName || '未记录' }}
          </text>
        </view>

        <view class="info-row">
          <text class="info-label">
            分析版本
          </text>

          <text class="info-value">
            {{ report.promptVersion || '未记录' }}
          </text>
        </view>
      </view>

      <button
        class="delete-button"
        :disabled="deleting"
        @click="confirmDelete"
      >
        {{ deleting ? '正在删除...' : '删除这份报告' }}
      </button>
    </template>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

const reportId = ref(null)
const report = ref(null)
const loading = ref(false)
const deleting = ref(false)
const errorText = ref('')

const reportPeriod = computed(() => {
  if (!report.value) {
    return ''
  }

  const parts = []

  if (report.value.periodMonth) {
    parts.push(
      formatMonth(report.value.periodMonth)
    )
  }

  if (report.value.savingsGoalId) {
    parts.push(
      `存钱目标 #${report.value.savingsGoalId}`
    )
  }

  return parts.join(' · ') || '全部数据'
})

async function loadReport() {
  if (!reportId.value) {
    errorText.value = '报告编号无效'
    return
  }

  loading.value = true
  errorText.value = ''

  try {
    const response = await request({
      url: `/api/ai/reports/${reportId.value}`,
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '报告加载失败'
      )
    }

    report.value = response.data
  } catch (error) {
    errorText.value = getErrorMessage(
      error,
      '报告加载失败，请稍后重试'
    )
  } finally {
    loading.value = false
  }
}

function confirmDelete() {
  if (deleting.value) {
    return
  }

  uni.showModal({
    title: '删除报告',
    content:
      '确定删除这份分析报告吗？账单、预算和存钱目标不会受到影响。',
    confirmText: '删除',
    confirmColor: '#b45c54',

    success: (result) => {
      if (result.confirm) {
        deleteReport()
      }
    }
  })
}

async function deleteReport() {
  deleting.value = true

  try {
    const response = await request({
      url: `/api/ai/reports/${reportId.value}`,
      method: 'DELETE'
    })

    if (response.code !== 1) {
      throw new Error(
        response.msg || '报告删除失败'
      )
    }

    uni.showToast({
      title: '已删除',
      icon: 'success'
    })

    setTimeout(() => {
      uni.navigateBack()
    }, 700)
  } catch (error) {
    uni.showToast({
      title: getErrorMessage(
        error,
        '报告删除失败，请重试'
      ),
      icon: 'none'
    })
  } finally {
    deleting.value = false
  }
}

function reportTypeText(type) {
  return {
    MONTHLY_CONSUMPTION: '月度消费分析',
    SAVINGS_GOAL: '存钱目标分析',
    COMPREHENSIVE: '综合财务分析'
  }[type] || '智能分析'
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

function priorityText(priority) {
  return {
    LOW: '一般',
    MEDIUM: '重要',
    HIGH: '优先'
  }[priority] || '建议'
}

function priorityClass(priority) {
  return {
    LOW: 'low-priority',
    MEDIUM: 'medium-priority',
    HIGH: 'high-priority'
  }[priority] || ''
}

function formatMonth(value) {
  if (!value || !value.includes('-')) {
    return value || ''
  }

  const [year, month] = value.split('-')

  return `${year}年${Number(month)}月`
}

function formatDateTime(value) {
  if (!value) {
    return ''
  }

  return value
    .replace('T', ' ')
    .substring(0, 16)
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

function goBack() {
  uni.navigateBack()
}

onLoad((options) => {
  const id = Number(options.id)

  if (!Number.isInteger(id) || id <= 0) {
    errorText.value = '报告编号无效'
    return
  }

  reportId.value = id
  loadReport()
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

.report-summary,
.content-section,
.report-info {
  padding: 28rpx;
  border: 1px solid #e1e8df;
  border-radius: 16rpx;
  background: #ffffff;
}

.summary-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.report-type,
.report-period,
.created-time {
  display: block;
}

.report-type {
  color: #344239;
  font-size: 31rpx;
  font-weight: 600;
}

.report-period {
  margin-top: 8rpx;
  color: #6d7c71;
  font-size: 23rpx;
}

.created-time {
  margin-top: 24rpx;
  color: #9aa19c;
  font-size: 21rpx;
}

.risk-tag,
.priority-tag {
  padding: 7rpx 14rpx;
  border-radius: 8rpx;
  font-size: 21rpx;
}

.low-risk,
.low-priority {
  background: #eaf4e7;
  color: #4f7855;
}

.medium-risk,
.medium-priority {
  background: #fff3dc;
  color: #9a7038;
}

.high-risk,
.high-priority {
  background: #f8e8e5;
  color: #ad5d54;
}

.content-section {
  margin-top: 22rpx;
}

.section-title {
  display: block;
  margin-bottom: 20rpx;
  color: #344239;
  font-size: 28rpx;
  font-weight: 600;
}

.analysis-content {
  color: #536057;
  font-size: 25rpx;
  line-height: 42rpx;
  white-space: pre-wrap;
}

.suggestion-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.suggestion-item {
  padding: 20rpx;
  border-radius: 12rpx;
  background: #f7f9f6;
}

.suggestion-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.suggestion-number {
  display: flex;
  width: 42rpx;
  height: 42rpx;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #dfeedd;
  color: #4f7355;
  font-size: 22rpx;
  font-weight: 600;
}

.suggestion-content {
  display: block;
  margin-top: 14rpx;
  color: #58665d;
  font-size: 24rpx;
  line-height: 38rpx;
}

.empty-suggestion {
  color: #929a94;
  font-size: 23rpx;
}

.report-info {
  margin-top: 22rpx;
}

.info-row {
  display: flex;
  min-height: 68rpx;
  align-items: center;
  justify-content: space-between;
}

.info-row + .info-row {
  border-top: 1px solid #edf1eb;
}

.info-label {
  color: #858e87;
  font-size: 23rpx;
}

.info-value {
  color: #536057;
  font-size: 23rpx;
}

.delete-button {
  margin-top: 30rpx;
  border: 1px solid #eadbd8;
  border-radius: 14rpx;
  background: #ffffff;
  color: #b45c54;
  font-size: 26rpx;
  line-height: 82rpx;
}

.delete-button::after,
.retry-button::after {
  border: none;
}

.delete-button[disabled] {
  opacity: 0.6;
}

.state {
  padding: 90rpx 20rpx;
  color: #89928b;
  text-align: center;
  font-size: 25rpx;
}

.retry-button {
  margin-top: 28rpx;
  border: 1px solid #d5e1d2;
  border-radius: 12rpx;
  background: #ffffff;
  color: #52775a;
  font-size: 24rpx;
  line-height: 72rpx;
}
</style>
