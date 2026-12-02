<template>
  <view class="page">
   <view class="heading">
     <view>
       <text class="title">
         存钱目标
       </text>

       <text class="subtitle">
         看见每一个目标正在慢慢靠近
       </text>
     </view>

     <button
       class="create-button"
       @click="openCreatePage"
     >
       <text class="create-icon">＋</text>
       <text>新增</text>
     </button>
   </view>

    <view class="status-tabs">
      <view
        v-for="item in statusOptions"
        :key="item.value"
        :class="[
          'status-tab',
          {
            active:
              activeStatus === item.value
          }
        ]"
        @click="selectStatus(item.value)"
      >
        {{ item.label }}
      </view>
    </view>

    <view
      v-if="loading"
      class="state-card"
    >
      正在加载存钱目标...
    </view>

    <view
      v-else-if="errorText"
      class="state-card"
    >
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadGoals(true)"
      >
        重新加载
      </button>
    </view>

    <view
      v-else-if="goals.length === 0"
      class="empty-card"
    >
      <text class="empty-icon">
        🌱
      </text>

      <text class="empty-title">
        还没有存钱目标
      </text>

      <text class="empty-text">
        下一步可以创建旅行、电脑或应急金等目标。
      </text>
    </view>

    <view
      v-else
      class="goal-list"
    >
      <view
		  v-for="goal in goals"
		  :key="goal.id"
		  class="goal-card"
		  @click="openGoalDetail(goal.id)"
		>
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

        <view class="amount-row">
          <view>
            <text class="amount-label">
              已经存下
            </text>

            <text class="saved-amount">
              ¥{{ formatMoney(goal.savedAmount) }}
            </text>
          </view>

          <view class="target-area">
            <text class="amount-label">
              目标金额
            </text>

            <text class="target-amount">
              ¥{{ formatMoney(goal.targetAmount) }}
            </text>
          </view>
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

        <view class="goal-summary">
          <text>
            还差
            ¥{{ formatMoney(goal.remainingAmount) }}
          </text>

          <text>
            截止 {{ goal.targetDate }}
          </text>
        </view>

        <view class="suggestion-card">
          <text class="suggestion-icon">
            ✦
          </text>

          <text>
            建议每周存
            ¥{{ formatMoney(
              goal.suggestedWeeklyAmount
            ) }}
          </text>
        </view>

        <text
          v-if="goal.remark"
          class="goal-remark"
        >
          {{ goal.remark }}
        </text>
      </view>
    </view>

    <button
      v-if="
        goals.length > 0 &&
        goals.length < total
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

    <BottomNav active-page="savings" />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'
import BottomNav from '../../components/BottomNav.vue'

const statusOptions = [
  {
    label: '全部',
    value: ''
  },
  {
    label: '进行中',
    value: 'ACTIVE'
  },
  {
    label: '已暂停',
    value: 'PAUSED'
  },
  {
    label: '已完成',
    value: 'COMPLETED'
  }
]

const activeStatus = ref('ACTIVE')
const goals = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = 20

const loading = ref(false)
const loadingMore = ref(false)
const errorText = ref('')

/**
 * 加载存钱目标。
 *
 * reset为true时重新读取第一页；
 * reset为false时读取下一页。
 */
async function loadGoals(reset = true) {
  if (reset) {
    loading.value = true
    errorText.value = ''
  } else {
    loadingMore.value = true
  }

  const requestedPage = reset
    ? 1
    : currentPage.value + 1

  try {
    const statusQuery =
      activeStatus.value
        ? `&status=${activeStatus.value}`
        : ''

    const response = await request({
      url:
        `/api/savings/goals?page=${requestedPage}` +
        `&pageSize=${pageSize}` +
        statusQuery,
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

    const rows = Array.isArray(
      response.data.rows
    )
      ? response.data.rows
      : []

    if (reset) {
      goals.value = rows
      currentPage.value = 1
    } else {
      goals.value.push(...rows)
      currentPage.value = requestedPage
    }

    total.value = Number(
      response.data.total || 0
    )
  } catch (error) {
    const message = getErrorMessage(
      error,
      '存钱目标加载失败，请稍后重试'
    )

    if (reset) {
      errorText.value = message
    } else {
      uni.showToast({
        title: message,
        icon: 'none'
      })
    }
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

/**
 * 切换目标状态。
 */
function selectStatus(status) {
  if (
    activeStatus.value === status ||
    loading.value
  ) {
    return
  }

  activeStatus.value = status
  loadGoals(true)
}

/**
 * 加载下一页目标。
 */
function loadMore() {
  if (
    loadingMore.value ||
    goals.value.length >= total.value
  ) {
    return
  }

  loadGoals(false)
}
/**
 * 打开新建存钱目标页面。
 */
function openCreatePage() {
  uni.navigateTo({
    url: '/pages/savings/create'
  })
}
/**
 * 打开存钱目标详情页。
 */
function openGoalDetail(goalId) {
  uni.navigateTo({
    url: `/pages/savings/detail?id=${goalId}`
  })
}

/**
 * 将金额统一显示成两位小数。
 */
function formatMoney(value) {
  const numberValue = Number(value || 0)

  return Number.isFinite(numberValue)
    ? numberValue.toFixed(2)
    : '0.00'
}

/**
 * 将目标完成比例转换成百分数。
 */
function formatPercent(ratio) {
  const percent =
    Number(ratio || 0) * 100

  return Math.round(
    Math.max(0, percent)
  )
}

/**
 * 将目标进度限制在进度条范围内。
 */
function progressWidth(ratio) {
  const percent =
    Number(ratio || 0) * 100

  const safePercent = Math.min(
    100,
    Math.max(0, percent)
  )

  return `${safePercent}%`
}

/**
 * 返回状态中文名称。
 */
function statusLabel(status) {
  const labels = {
    ACTIVE: '进行中',
    PAUSED: '已暂停',
    COMPLETED: '已完成'
  }

  return labels[status] || status
}

/**
 * 返回状态对应的样式。
 */
function statusClass(status) {
  return {
    ACTIVE: 'active-status',
    PAUSED: 'paused-status',
    COMPLETED: 'completed-status'
  }[status] || ''
}

/**
 * 统一提取错误信息。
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

onShow(() => {
  loadGoals(true)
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
  padding: 40rpx 36rpx 170rpx;
}

.brand-header {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-bottom: 36rpx;
}

.brand-icon {
  display: flex;
  width: 88rpx;
  height: 88rpx;
  align-items: center;
  justify-content: center;
  border-radius: 28rpx;
  background: #d9efcc;
  font-size: 42rpx;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.brand-name {
  color: #315c42;
  font-size: 34rpx;
  font-weight: 700;
}

.brand-caption {
  color: #8a968d;
  font-size: 22rpx;
}

.heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  margin-bottom: 30rpx;
}

.create-button {
  display: flex;
  height: 72rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  gap: 5rpx;
  margin: 0;
  padding: 0 24rpx;
  border: none;
  border-radius: 36rpx;
  background: #e3f1dd;
  color: #417553;
  font-size: 25rpx;
  font-weight: 600;
  line-height: 72rpx;
  box-shadow: 0 5rpx 14rpx rgba(65, 117, 83, 0.12);
}

.create-icon {
  font-size: 32rpx;
  font-weight: 400;
  line-height: 1;
}

.create-button::after {
  border: none;
}

.create-button:active {
  background: #d5e9ce;
  transform: scale(0.97);
}

.title,
.subtitle {
  display: block;
}

.title {
  color: #315c42;
  font-size: 40rpx;
  font-weight: 700;
}

.subtitle {
  margin-top: 8rpx;
  color: #8a968d;
  font-size: 23rpx;
}

.status-tabs {
  display: flex;
  gap: 10rpx;
  margin-bottom: 24rpx;
  padding: 8rpx;
  border-radius: 16rpx;
  background: #eaf2e8;
}

.status-tab {
  flex: 1;
  padding: 16rpx 6rpx;
  border-radius: 12rpx;
  color: #7d8d80;
  text-align: center;
  font-size: 22rpx;
}

.status-tab.active {
  background: #ffffff;
  color: #417553;
  font-weight: 600;
  box-shadow:
    0 4rpx 14rpx
    rgba(65, 117, 83, 0.08);
}

.goal-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.goal-card {
  padding: 30rpx;
  border: 1px solid #e4ece1;
  border-radius: 24rpx;
  cursor: pointer;
  background: #ffffff;
}
.goal-card:active {
  background: #f9fcf7;
  transform: scale(0.995);
}

.goal-heading,
.goal-title-area,
.amount-row,
.goal-summary {
  display: flex;
  align-items: center;
}

.goal-heading,
.amount-row,
.goal-summary {
  justify-content: space-between;
}

.goal-title-area {
  min-width: 0;
  gap: 12rpx;
}

.goal-name {
  overflow: hidden;
  color: #315c42;
  font-size: 30rpx;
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
  font-size: 32rpx;
  font-weight: 700;
}

.amount-row {
  margin-top: 28rpx;
}

.amount-label,
.saved-amount,
.target-amount {
  display: block;
}

.amount-label {
  color: #96a098;
  font-size: 21rpx;
}

.saved-amount {
  margin-top: 7rpx;
  color: #417553;
  font-size: 38rpx;
  font-weight: 700;
}

.target-area {
  text-align: right;
}

.target-amount {
  margin-top: 7rpx;
  color: #617265;
  font-size: 28rpx;
  font-weight: 600;
}

.progress-track {
  height: 16rpx;
  margin-top: 26rpx;
  overflow: hidden;
  border-radius: 8rpx;
  background: #edf3eb;
}

.progress-fill {
  height: 100%;
  border-radius: 8rpx;
  background: linear-gradient(
    90deg,
    #86bb8b,
    #b8d99f
  );
}

.goal-summary {
  margin-top: 14rpx;
  color: #8a968d;
  font-size: 22rpx;
}

.suggestion-card {
  display: flex;
  align-items: center;
  gap: 10rpx;
  margin-top: 22rpx;
  padding: 18rpx 20rpx;
  border-radius: 15rpx;
  background: #f3f8f0;
  color: #617265;
  font-size: 23rpx;
}

.suggestion-icon {
  color: #417553;
}

.goal-remark {
  display: block;
  margin-top: 16rpx;
  color: #929c94;
  font-size: 22rpx;
  line-height: 1.5;
}

.state-card,
.empty-card {
  padding: 70rpx 28rpx;
  border: 1px dashed #dbe7d9;
  border-radius: 22rpx;
  background: #ffffff;
  color: #8a968d;
  text-align: center;
}

.empty-card {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.empty-icon {
  margin-bottom: 16rpx;
  font-size: 54rpx;
}

.empty-title {
  color: #506957;
  font-size: 28rpx;
  font-weight: 600;
}

.empty-text {
  max-width: 500rpx;
  margin-top: 12rpx;
  font-size: 23rpx;
  line-height: 1.6;
}

.retry-button,
.load-more-button {
  margin: 24rpx auto 0;
  border: 1px solid #d7e5d5;
  border-radius: 12rpx;
  background: #ffffff;
  color: #417553;
  font-size: 23rpx;
}

.load-more-button {
  width: 100%;
  line-height: 72rpx;
}

.retry-button::after,
.load-more-button::after {
  border: none;
}
</style>
