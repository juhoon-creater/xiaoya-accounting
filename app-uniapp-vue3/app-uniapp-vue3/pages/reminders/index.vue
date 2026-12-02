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
          提醒管理
        </text>

        <text class="page-subtitle">
          别让续费和固定支出悄悄溜走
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

    <view class="type-tabs">
      <view
        v-for="item in typeOptions"
        :key="item.value"
        :class="[
          'type-tab',
          {
            active:
              activeType === item.value
          }
        ]"
        @click="selectType(item.value)"
      >
        {{ item.label }}
      </view>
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
      正在加载提醒...
    </view>

    <view
      v-else-if="errorText"
      class="state-card"
    >
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadReminders(true)"
      >
        重新加载
      </button>
    </view>

    <view
      v-else-if="reminders.length === 0"
      class="empty-card"
    >
      <text class="empty-icon">⏰</text>

      <text class="empty-title">
        这里还没有提醒
      </text>

      <text class="empty-text">
        下一步可以创建会员续费、房租或其他固定支出提醒。
      </text>
    </view>

    <view
      v-else
      class="reminder-list"
    >
      <view
        v-for="reminder in reminders"
        :key="reminder.id"
        class="reminder-card"
        @click="openReminderEditor(reminder.id)"
      >
        <view class="card-heading">
          <view
            :class="[
              'reminder-icon',
              reminder.reminderType === 'RENEWAL'
                ? 'renewal-icon'
                : 'expense-icon'
            ]"
          >
            {{
              reminder.reminderType === 'RENEWAL'
                ? '↻'
                : '¥'
            }}
          </view>

          <view class="title-area">
            <view class="title-row">
              <text class="reminder-title">
                {{ reminder.title }}
              </text>

              <text
                :class="[
                  'status-label',
                  statusClass(reminder.status)
                ]"
              >
                {{ statusLabel(reminder.status) }}
              </text>
            </view>

            <text class="type-label">
              {{ typeLabel(reminder.reminderType) }}
            </text>
          </view>

          <text
            v-if="reminder.amount"
            class="amount"
          >
            ¥{{ formatMoney(reminder.amount) }}
          </text>
        </view>

        <view class="due-card">
          <view>
            <text class="due-label">
              下次日期
            </text>

            <text class="due-date">
              {{ reminder.nextDueDate }}
            </text>
          </view>

          <view class="due-right">
            <text class="due-label">
              提醒时间
            </text>

            <text class="due-time">
              {{
                formatReminderTime(
                  reminder.remindTime
                )
              }}
            </text>
          </view>
        </view>

        <view class="meta-row">
          <text class="meta-item">
            {{
              remindDaysLabel(
                reminder.remindDaysBefore
              )
            }}
          </text>

          <text class="meta-dot">·</text>

          <text class="meta-item">
            {{ repeatLabel(reminder.repeatType) }}
          </text>
        </view>

        <text
          v-if="reminder.remark"
          class="remark"
        >
          {{ reminder.remark }}
        </text>
      </view>
    </view>

    <button
      v-if="
        reminders.length > 0 &&
        reminders.length < total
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
import { onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

const typeOptions = [
  {
    label: '全部',
    value: ''
  },
  {
    label: '续费',
    value: 'RENEWAL'
  },
  {
    label: '固定支出',
    value: 'FIXED_EXPENSE'
  }
]

const statusOptions = [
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

const activeType = ref('')
const activeStatus = ref('ACTIVE')

const reminders = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = 20

const loading = ref(false)
const loadingMore = ref(false)
const errorText = ref('')

/**
 * 加载当前用户的提醒。
 *
 * reset为true时重新加载第一页，
 * false时继续加载下一页。
 */
async function loadReminders(reset = true) {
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
    const queryParts = [
      `page=${requestedPage}`,
      `pageSize=${pageSize}`
    ]

    if (activeStatus.value) {
      queryParts.push(
        `status=${activeStatus.value}`
      )
    }

    if (activeType.value) {
      queryParts.push(
        `reminderType=${activeType.value}`
      )
    }

    const response = await request({
      url:
        `/api/reminders?${queryParts.join('&')}`,
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '提醒加载失败'
      )
    }

    const rows = Array.isArray(
      response.data.rows
    )
      ? response.data.rows
      : []

    if (reset) {
      reminders.value = rows
      currentPage.value = 1
    } else {
      reminders.value.push(...rows)
      currentPage.value = requestedPage
    }

    total.value = Number(
      response.data.total || 0
    )
  } catch (error) {
    const message = getErrorMessage(
      error,
      '提醒加载失败，请稍后重试'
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
 * 按提醒类型重新查询。
 */
function selectType(type) {
  if (
    activeType.value === type ||
    loading.value
  ) {
    return
  }

  activeType.value = type
  loadReminders(true)
}

/**
 * 按提醒状态重新查询。
 */
function selectStatus(status) {
  if (
    activeStatus.value === status ||
    loading.value
  ) {
    return
  }

  activeStatus.value = status
  loadReminders(true)
}

/**
 * 加载下一页。
 */
function loadMore() {
  if (
    loadingMore.value ||
    reminders.value.length >= total.value
  ) {
    return
  }

  loadReminders(false)
}
/**
 * 打开提醒编辑页面。
 */
function openReminderEditor(reminderId) {
  uni.navigateTo({
    url: `/pages/reminders/create?id=${reminderId}`
  })
}
/**
 * 打开新建提醒页面。
 */
function openCreatePage() {
  uni.navigateTo({
    url: '/pages/reminders/create'
  })
}

/**
 * 返回账单首页。
 */
function goBack() {
  uni.navigateBack({
    delta: 1,
    fail: () => {
      uni.redirectTo({
        url: '/pages/home/index'
      })
    }
  })
}

/**
 * 提醒类型中文名称。
 */
function typeLabel(type) {
  return {
    RENEWAL: '续费提醒',
    FIXED_EXPENSE: '固定支出'
  }[type] || type
}

/**
 * 提醒状态中文名称。
 */
function statusLabel(status) {
  return {
    ACTIVE: '进行中',
    PAUSED: '已暂停',
    COMPLETED: '已完成'
  }[status] || status
}

/**
 * 提醒状态样式。
 */
function statusClass(status) {
  return {
    ACTIVE: 'active-status',
    PAUSED: 'paused-status',
    COMPLETED: 'completed-status'
  }[status] || ''
}

/**
 * 重复周期中文名称。
 */
function repeatLabel(type) {
  return {
    NONE: '仅提醒一次',
    WEEKLY: '每周重复',
    MONTHLY: '每月重复',
    YEARLY: '每年重复'
  }[type] || type
}

/**
 * 提前提醒天数说明。
 */
function remindDaysLabel(days) {
  const numberValue = Number(days || 0)

  return numberValue === 0
    ? '到期当天提醒'
    : `提前${numberValue}天提醒`
}

/**
 * HH:mm:ss只显示HH:mm。
 */
function formatReminderTime(value) {
  if (!value) {
    return '--:--'
  }

  return String(value).slice(0, 5)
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

onShow(() => {
  loadReminders(true)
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

.page-title,
.page-subtitle {
  display: block;
}

.page-title {
  color: #315c42;
  font-size: 37rpx;
  font-weight: 700;
}

.page-subtitle {
  margin-top: 5rpx;
  color: #8a968d;
  font-size: 22rpx;
}

.type-tabs,
.status-tabs {
  display: flex;
  padding: 8rpx;
  border-radius: 17rpx;
  background: #eaf2e8;
}

.type-tabs {
  gap: 10rpx;
}

.status-tabs {
  gap: 8rpx;
  margin-top: 14rpx;
  margin-bottom: 24rpx;
}

.type-tab,
.status-tab {
  flex: 1;
  border-radius: 13rpx;
  color: #7d8d80;
  text-align: center;
}

.type-tab {
  padding: 17rpx 8rpx;
  font-size: 23rpx;
}

.status-tab {
  padding: 14rpx 6rpx;
  font-size: 21rpx;
}

.type-tab.active,
.status-tab.active {
  background: #ffffff;
  color: #417553;
  font-weight: 600;
  box-shadow:
    0 4rpx 14rpx
    rgba(65, 117, 83, 0.08);
}

.reminder-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.reminder-card {
  padding: 28rpx;
  border: 1px solid #e4ece1;
  border-radius: 24rpx;
  background: #ffffff;
}

.card-heading,
.title-row,
.due-card,
.meta-row {
  display: flex;
  align-items: center;
}

.card-heading,
.due-card {
  justify-content: space-between;
}

.reminder-icon {
  display: flex;
  width: 70rpx;
  height: 70rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border-radius: 21rpx;
  font-size: 31rpx;
  font-weight: 700;
}

.renewal-icon {
  background: #e5f3df;
  color: #417553;
}

.expense-icon {
  background: #fff0e4;
  color: #ad704e;
}

.title-area {
  min-width: 0;
  flex: 1;
  margin-left: 17rpx;
}

.title-row {
  min-width: 0;
  gap: 10rpx;
}

.reminder-title {
  overflow: hidden;
  color: #405447;
  font-size: 27rpx;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.type-label {
  display: block;
  margin-top: 5rpx;
  color: #929c94;
  font-size: 21rpx;
}

.status-label {
  flex-shrink: 0;
  padding: 5rpx 12rpx;
  border-radius: 18rpx;
  font-size: 19rpx;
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

.amount {
  flex-shrink: 0;
  margin-left: 14rpx;
  color: #417553;
  font-size: 27rpx;
  font-weight: 700;
}

.due-card {
  margin-top: 24rpx;
  padding: 21rpx;
  border-radius: 17rpx;
  background: #f4f8f2;
}

.due-label,
.due-date,
.due-time {
  display: block;
}

.due-label {
  color: #95a098;
  font-size: 20rpx;
}

.due-date,
.due-time {
  margin-top: 6rpx;
  color: #53665a;
  font-size: 24rpx;
  font-weight: 600;
}

.due-right {
  text-align: right;
}

.meta-row {
  gap: 10rpx;
  margin-top: 18rpx;
  color: #849087;
  font-size: 21rpx;
}

.meta-dot {
  color: #b3bbb5;
}

.remark {
  display: block;
  margin-top: 15rpx;
  color: #919b93;
  font-size: 21rpx;
  line-height: 1.6;
}

.empty-card,
.state-card {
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
  font-size: 50rpx;
}

.empty-title {
  margin-top: 15rpx;
  color: #506957;
  font-size: 27rpx;
  font-weight: 600;
}

.empty-text {
  max-width: 500rpx;
  margin-top: 10rpx;
  font-size: 22rpx;
  line-height: 1.6;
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
.top-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}

.create-button {
  display: flex;
  height: 66rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  gap: 4rpx;
  margin: 0;
  padding: 0 22rpx;
  border: none;
  border-radius: 33rpx;
  background: #e3f1dd;
  color: #417553;
  font-size: 23rpx;
  font-weight: 600;
  line-height: 66rpx;
}

.create-icon {
  font-size: 30rpx;
  line-height: 1;
}

.create-button::after {
  border: none;
}

.create-button:active {
  background: #d5e9ce;
  transform: scale(0.97);
}
.reminder-card:active {
  background: #f8fbf6;
  transform: scale(0.995);
}
</style>
