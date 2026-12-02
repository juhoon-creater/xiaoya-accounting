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
          目标详情
        </text>

        <text class="page-subtitle">
          每一次积累都算数
        </text>
      </view>

      <button
        v-if="goal"
        class="manage-button"
        @click="openManagePage"
      >
        管理
      </button>
    </view>

    <view
      v-if="loading"
      class="state-card"
    >
      正在加载目标详情...
    </view>

    <view
      v-else-if="errorText"
      class="state-card"
    >
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadPageData"
      >
        重新加载
      </button>
    </view>

    <template v-else-if="goal">
      <view class="goal-card">
        <view class="goal-heading">
          <view class="goal-title-area">
            <text class="goal-name">
              {{ goal.name }}
            </text>

            <text
              :class="[
                'status-label',
                statusClass(goal.status)
              ]"
            >
              {{ statusLabel(goal.status) }}
            </text>
          </view>

          <text class="goal-percent">
            {{ formatPercent(goal.progressRatio) }}%
          </text>
        </view>

        <view class="amount-area">
          <text class="amount-label">
            已经存下
          </text>

          <text class="saved-amount">
            ¥{{ formatMoney(goal.savedAmount) }}
          </text>

          <text class="target-text">
            目标 ¥{{ formatMoney(goal.targetAmount) }}
          </text>
        </view>

        <view class="progress-track">
          <view
            class="progress-fill"
            :style="{
              width: progressWidth(
                goal.progressRatio
              )
            }"
          ></view>
        </view>

        <view class="progress-summary">
          <text>
            还差 ¥{{ formatMoney(goal.remainingAmount) }}
          </text>

          <text>
            {{ formatPercent(goal.progressRatio) }}%
          </text>
        </view>
      </view>
      <view
        v-if="goal.status === 'ACTIVE'"
        class="action-grid"
      >
        <button
          class="action-button deposit-button"
          @click="openRecordPage('DEPOSIT')"
        >
          <text class="action-icon">＋</text>
          <text>存入</text>
        </button>

        <button
          class="action-button withdrawal-button"
          @click="openRecordPage('WITHDRAWAL')"
        >
          <text class="action-icon">－</text>
          <text>取出</text>
        </button>
      </view>

      <view
        v-else
        class="status-tip"
      >
        {{
          goal.status === 'PAUSED'
            ? '目标已暂停，恢复后才能继续存入或取出'
            : '目标已经完成，不能继续修改存钱记录'
        }}
      </view>
      <view class="suggestion-grid">
        <view class="suggestion-card">
          <text class="suggestion-label">
            建议每周存
          </text>

          <text class="suggestion-value">
            ¥{{ formatMoney(goal.suggestedWeeklyAmount) }}
          </text>
        </view>

        <view class="suggestion-card">
          <text class="suggestion-label">
            建议每月存
          </text>

          <text class="suggestion-value">
            ¥{{ formatMoney(goal.suggestedMonthlyAmount) }}
          </text>
        </view>
      </view>

      <view class="info-card">
        <text class="section-title">
          目标时间
        </text>

        <view class="date-row">
          <view class="date-item">
            <text class="info-label">
              开始日期
            </text>

            <text class="info-value">
              {{ goal.startDate }}
            </text>
          </view>

          <view class="date-line"></view>

          <view class="date-item right-date">
            <text class="info-label">
              计划完成
            </text>

            <text class="info-value">
              {{ goal.targetDate }}
            </text>
          </view>
        </view>

        <view class="time-heading">
          <text class="info-label">
            时间进度
          </text>

          <text class="time-percent">
            {{ formatPercent(goal.timeProgressRatio) }}%
          </text>
        </view>

        <view class="time-track">
          <view
            class="time-fill"
            :style="{
              width: progressWidth(
                goal.timeProgressRatio
              )
            }"
          ></view>
        </view>
      </view>

      <view
        v-if="goal.remark"
        class="remark-card"
      >
        <text class="section-title">
          目标备注
        </text>

        <text class="remark-text">
          {{ goal.remark }}
        </text>
      </view>

      <view class="record-section">
        <view class="section-heading">
          <view>
            <text class="section-title">
              存钱记录
            </text>

            <text class="record-subtitle">
              共 {{ recordTotal }} 条记录
            </text>
          </view>
        </view>

        <view
          v-if="records.length === 0"
          class="empty-record"
        >
          <text class="empty-icon">🌱</text>

          <text class="empty-title">
            还没有存钱记录
          </text>

          <text class="empty-text">
            下一步我们会在这里加入存入和取出功能。
          </text>
        </view>

        <view
          v-else
          class="record-list"
        >
          <view
            v-for="record in records"
            :key="record.id"
            class="record-item"
            @click="openRecordEditor(record)"
          >
            <view
              :class="[
                'record-icon',
                record.recordType === 'DEPOSIT'
                  ? 'deposit-icon'
                  : 'withdrawal-icon'
              ]"
            >
              {{
                record.recordType === 'DEPOSIT'
                  ? '＋'
                  : '－'
              }}
            </view>
			<text class="record-arrow">
			  ›
			</text>

            <view class="record-content">
              <text class="record-type">
                {{ recordTypeLabel(record.recordType) }}
              </text>

              <text class="record-date">
                {{ record.recordDate }}
              </text>

              <text
                v-if="record.remark"
                class="record-remark"
              >
                {{ record.remark }}
              </text>
            </view>

            <text
              :class="[
                'record-amount',
                record.recordType === 'DEPOSIT'
                  ? 'deposit-amount'
                  : 'withdrawal-amount'
              ]"
            >
              {{
                record.recordType === 'DEPOSIT'
                  ? '+'
                  : '-'
              }}¥{{ formatMoney(record.amount) }}
            </text>
          </view>
        </view>

        <button
          v-if="records.length < recordTotal"
          class="load-more-button"
          :disabled="loadingMore"
          @click="loadMoreRecords"
        >
          {{
            loadingMore
              ? '加载中...'
              : '加载更多'
          }}
        </button>
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import {
  onLoad,
  onShow
} from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

const goalId = ref(null)
const goal = ref(null)
const records = ref([])
const recordTotal = ref(0)
const recordPage = ref(1)
const pageSize = 20

const loading = ref(false)
const loadingMore = ref(false)
const errorText = ref('')

/**
 * 接收目标列表传递过来的目标ID。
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
})

/**
 * 每次进入详情页时重新加载数据。
 *
 * 后续从编辑或存钱页面返回时，
 * 也能自动显示最新数据。
 */
onShow(() => {
  if (goalId.value) {
    loadPageData()
  }
})

/**
 * 同时加载目标详情和第一页存钱记录。
 */
async function loadPageData() {
  if (!goalId.value) {
    return
  }

  loading.value = true
  errorText.value = ''

  try {
    const [
      goalResponse,
      recordResponse
    ] = await Promise.all([
      request({
        url: `/api/savings/goals/${goalId.value}`,
        method: 'GET'
      }),
      request({
        url:
          `/api/savings/goals/${goalId.value}/records` +
          `?page=1&pageSize=${pageSize}`,
        method: 'GET'
      })
    ])

    if (
      goalResponse.code !== 1 ||
      !goalResponse.data
    ) {
      throw new Error(
        goalResponse.msg || '目标详情加载失败'
      )
    }

    if (
      recordResponse.code !== 1 ||
      !recordResponse.data
    ) {
      throw new Error(
        recordResponse.msg || '存钱记录加载失败'
      )
    }

    goal.value = goalResponse.data
    records.value = Array.isArray(
      recordResponse.data.rows
    )
      ? recordResponse.data.rows
      : []

    recordTotal.value = Number(
      recordResponse.data.total || 0
    )

    recordPage.value = 1
  } catch (error) {
    errorText.value = getErrorMessage(
      error,
      '目标详情加载失败，请稍后重试'
    )
  } finally {
    loading.value = false
  }
}

/**
 * 分页加载更多存钱记录。
 */
async function loadMoreRecords() {
  if (
    loadingMore.value ||
    records.value.length >= recordTotal.value
  ) {
    return
  }

  loadingMore.value = true
  const nextPage = recordPage.value + 1

  try {
    const response = await request({
      url:
        `/api/savings/goals/${goalId.value}/records` +
        `?page=${nextPage}&pageSize=${pageSize}`,
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '存钱记录加载失败'
      )
    }

    const rows = Array.isArray(
      response.data.rows
    )
      ? response.data.rows
      : []

    records.value.push(...rows)
    recordTotal.value = Number(
      response.data.total || 0
    )
    recordPage.value = nextPage
  } catch (error) {
    uni.showToast({
      title: getErrorMessage(
        error,
        '加载失败，请稍后重试'
      ),
      icon: 'none'
    })
  } finally {
    loadingMore.value = false
  }
}
/**
 * 打开目标管理页面。
 */
function openManagePage() {
  uni.navigateTo({
    url: `/pages/savings/edit?id=${goalId.value}`
  })
}
/**
 * 打开新增存钱记录页面。
 *
 * DEPOSIT表示存入，WITHDRAWAL表示取出。
 */
function openRecordPage(recordType) {
  uni.navigateTo({
    url:
      `/pages/savings/record?goalId=${goalId.value}` +
      `&type=${recordType}`
  })
}
/**
 * 打开存钱记录编辑页面。
 *
 * 记录列表已经包含完整记录数据，
 * 因此先临时保存，再交给记录页面读取。
 */
function openRecordEditor(record) {
  uni.setStorageSync(
    'editingSavingsRecord',
    record
  )

  uni.navigateTo({
    url:
      `/pages/savings/record` +
      `?mode=edit` +
      `&goalId=${goalId.value}` +
      `&recordId=${record.id}`
  })
}

/**
 * 返回上一页。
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
 * 金额统一显示两位小数。
 */
function formatMoney(value) {
  const numberValue = Number(value || 0)

  return Number.isFinite(numberValue)
    ? numberValue.toFixed(2)
    : '0.00'
}

/**
 * 将小数比例转换成百分数。
 */
function formatPercent(ratio) {
  const percent =
    Number(ratio || 0) * 100

  return Math.round(
    Math.max(0, percent)
  )
}

/**
 * 把进度限制在进度条显示范围内。
 */
function progressWidth(ratio) {
  const percent =
    Number(ratio || 0) * 100

  return `${Math.min(
    100,
    Math.max(0, percent)
  )}%`
}

/**
 * 返回目标状态的中文名称。
 */
function statusLabel(status) {
  return {
    ACTIVE: '进行中',
    PAUSED: '已暂停',
    COMPLETED: '已完成'
  }[status] || status
}

/**
 * 返回目标状态样式。
 */
function statusClass(status) {
  return {
    ACTIVE: 'active-status',
    PAUSED: 'paused-status',
    COMPLETED: 'completed-status'
  }[status] || ''
}

/**
 * 返回存钱记录类型的中文名称。
 */
function recordTypeLabel(recordType) {
  return recordType === 'DEPOSIT'
    ? '存入'
    : '取出'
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
  min-width: 0;
  flex: 1;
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

.goal-card,
.info-card,
.remark-card,
.record-section {
  border: 1px solid #e4ece1;
  border-radius: 24rpx;
  background: #ffffff;
}

.goal-card {
  padding: 30rpx;
}

.goal-heading,
.goal-title-area,
.progress-summary,
.time-heading,
.section-heading,
.record-item {
  display: flex;
  align-items: center;
}

.goal-heading,
.progress-summary,
.time-heading,
.section-heading {
  justify-content: space-between;
}

.goal-title-area {
  min-width: 0;
  gap: 12rpx;
}

.goal-name {
  overflow: hidden;
  color: #315c42;
  font-size: 31rpx;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-label {
  flex-shrink: 0;
  padding: 6rpx 13rpx;
  border-radius: 20rpx;
  font-size: 20rpx;
}

.active-status {
  background: #e5f3df;
  color: #417553;
}

.paused-status {
  background: #fff2da;
  color: #a17333;
}

.completed-status {
  background: #e8f0f7;
  color: #52718a;
}

.goal-percent {
  flex-shrink: 0;
  color: #417553;
  font-size: 33rpx;
  font-weight: 700;
}

.amount-area {
  margin-top: 30rpx;
  text-align: center;
}

.amount-label,
.saved-amount,
.target-text {
  display: block;
}

.amount-label {
  color: #94a097;
  font-size: 22rpx;
}

.saved-amount {
  margin-top: 8rpx;
  color: #417553;
  font-size: 54rpx;
  font-weight: 700;
}

.target-text {
  margin-top: 5rpx;
  color: #8a968d;
  font-size: 23rpx;
}

.progress-track,
.time-track {
  overflow: hidden;
  background: #edf3eb;
}

.progress-track {
  height: 17rpx;
  margin-top: 28rpx;
  border-radius: 9rpx;
}

.progress-fill {
  height: 100%;
  border-radius: 9rpx;
  background: linear-gradient(
    90deg,
    #79ad82,
    #b4d99c
  );
}

.progress-summary {
  margin-top: 14rpx;
  color: #87948a;
  font-size: 22rpx;
}

.suggestion-grid {
  display: flex;
  gap: 18rpx;
  margin-top: 20rpx;
}

.suggestion-card {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 8rpx;
  padding: 24rpx;
  border-radius: 20rpx;
  background: #edf6e9;
}

.suggestion-label {
  color: #7c8c80;
  font-size: 21rpx;
}

.suggestion-value {
  color: #417553;
  font-size: 29rpx;
  font-weight: 700;
}

.info-card,
.remark-card,
.record-section {
  margin-top: 20rpx;
  padding: 28rpx;
}

.section-title {
  display: block;
  color: #506957;
  font-size: 27rpx;
  font-weight: 700;
}

.date-row {
  display: flex;
  align-items: center;
  margin-top: 26rpx;
}

.date-item {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 9rpx;
}

.right-date {
  text-align: right;
}

.date-line {
  width: 60rpx;
  height: 2rpx;
  margin: 0 18rpx;
  background: #dfe9dc;
}

.info-label {
  color: #96a098;
  font-size: 21rpx;
}

.info-value {
  color: #526458;
  font-size: 24rpx;
  font-weight: 600;
}

.time-heading {
  margin-top: 30rpx;
}

.time-percent {
  color: #417553;
  font-size: 22rpx;
  font-weight: 600;
}

.time-track {
  height: 12rpx;
  margin-top: 12rpx;
  border-radius: 6rpx;
}

.time-fill {
  height: 100%;
  border-radius: 6rpx;
  background: #efb47e;
}

.remark-text {
  display: block;
  margin-top: 16rpx;
  color: #77847a;
  font-size: 23rpx;
  line-height: 1.7;
}

.record-subtitle {
  display: block;
  margin-top: 7rpx;
  color: #99a29b;
  font-size: 21rpx;
}

.record-list {
  margin-top: 20rpx;
}

.record-item {
  padding: 22rpx 0;
  border-bottom: 1px solid #edf2eb;
}

.record-item:last-child {
  border-bottom: none;
}

.record-icon {
  display: flex;
  width: 68rpx;
  height: 68rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border-radius: 20rpx;
  font-size: 30rpx;
  font-weight: 600;
}

.deposit-icon {
  background: #e5f3df;
  color: #417553;
}

.withdrawal-icon {
  background: #fff0e4;
  color: #ba7754;
}

.record-content {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 4rpx;
  margin-left: 18rpx;
}

.record-type {
  color: #506357;
  font-size: 25rpx;
  font-weight: 600;
}

.record-date,
.record-remark {
  color: #99a29b;
  font-size: 20rpx;
}

.record-remark {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.record-amount {
  flex-shrink: 0;
  margin-left: 12rpx;
  font-size: 25rpx;
  font-weight: 700;
}

.deposit-amount {
  color: #417553;
}

.withdrawal-amount {
  color: #ba7754;
}

.empty-record,
.state-card {
  text-align: center;
}

.empty-record {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 58rpx 20rpx 34rpx;
}

.empty-icon {
  font-size: 48rpx;
}

.empty-title {
  margin-top: 14rpx;
  color: #5b6f60;
  font-size: 25rpx;
  font-weight: 600;
}

.empty-text {
  margin-top: 9rpx;
  color: #98a19a;
  font-size: 21rpx;
}

.state-card {
  padding: 70rpx 28rpx;
  border: 1px dashed #dbe7d9;
  border-radius: 22rpx;
  background: #ffffff;
  color: #8a968d;
}

.retry-button,
.load-more-button {
  margin: 24rpx auto 0;
  border: 1px solid #d7e5d5;
  border-radius: 14rpx;
  background: #ffffff;
  color: #417553;
  font-size: 23rpx;
}

.retry-button::after,
.load-more-button::after {
  border: none;
}

.load-more-button {
  width: 100%;
  line-height: 72rpx;
}
.action-grid {
  display: flex;
  gap: 18rpx;
  margin-top: 20rpx;
}

.action-button {
  display: flex;
  height: 82rpx;
  flex: 1;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  margin: 0;
  padding: 0;
  border: none;
  border-radius: 20rpx;
  font-size: 26rpx;
  font-weight: 600;
  line-height: 82rpx;
}

.action-button::after {
  border: none;
}

.action-icon {
  font-size: 32rpx;
  line-height: 1;
}

.deposit-button {
  background: #dfeeda;
  color: #417553;
}

.withdrawal-button {
  background: #fff0e4;
  color: #ae6d4d;
}

.action-button:active {
  transform: scale(0.98);
}

.status-tip {
  margin-top: 20rpx;
  padding: 22rpx;
  border-radius: 18rpx;
  background: #f0f3ef;
  color: #879188;
  text-align: center;
  font-size: 22rpx;
}
.manage-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 24rpx;
  border: none;
  border-radius: 30rpx;
  background: #e3f1dd;
  color: #417553;
  font-size: 23rpx;
  font-weight: 600;
  line-height: 62rpx;
}

.manage-button::after {
  border: none;
}

.manage-button:active {
  background: #d5e9ce;
}
.record-item {
  cursor: pointer;
}

.record-item:active {
  background: #f8fbf6;
}

.record-arrow {
  flex-shrink: 0;
  margin-left: 12rpx;
  color: #aab3ac;
  font-size: 34rpx;
}
</style>
