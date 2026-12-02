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
          消息中心
        </text>

        <text class="page-subtitle">
          预算、目标和提醒都在这里
        </text>
      </view>

      <button
        v-if="unreadCount > 0"
        class="read-all-button"
        :disabled="markingAll"
        @click="confirmMarkAllRead"
      >
        {{
          markingAll
            ? '处理中'
            : '全部已读'
        }}
      </button>
    </view>

    <view class="summary-card">
      <view>
        <text class="summary-label">
          未读消息
        </text>

        <text class="summary-value">
          {{ unreadCount }}
        </text>
      </view>

      <view class="summary-icon">
        🔔
      </view>
    </view>

    <view class="read-tabs">
      <view
        v-for="item in readOptions"
        :key="item.label"
        :class="[
          'read-tab',
          {
            active:
              activeRead === item.value
          }
        ]"
        @click="selectReadStatus(item.value)"
      >
        {{ item.label }}
      </view>
    </view>

    <view
      v-if="loading"
      class="state-card"
    >
      正在加载消息...
    </view>

    <view
      v-else-if="errorText"
      class="state-card"
    >
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="reloadPage"
      >
        重新加载
      </button>
    </view>

    <view
      v-else-if="notifications.length === 0"
      class="empty-card"
    >
      <text class="empty-icon">🔔</text>

      <text class="empty-title">
        暂时没有消息
      </text>

      <text class="empty-text">
        当预算接近上限、存钱进度落后或提醒到期时，消息会出现在这里。
      </text>
    </view>

    <view
      v-else
      class="notification-list"
    >
      <view
        v-for="notification in notifications"
        :key="notification.id"
        :class="[
          'notification-card',
          {
            unread: !notification.read
          }
        ]"
      >
        <view
          :class="[
            'notification-icon',
            notificationIconClass(
              notification.notificationType
            )
          ]"
        >
          {{
            notificationIcon(
              notification.notificationType
            )
          }}
        </view>

        <view class="notification-content">
          <view class="notification-heading">
            <text class="notification-title">
              {{ notification.title }}
            </text>

            <view
              v-if="!notification.read"
              class="unread-dot"
            ></view>
          </view>

          <text class="notification-type">
            {{
              notificationTypeLabel(
                notification.notificationType
              )
            }}
          </text>

          <text class="notification-text">
            {{ notification.content }}
          </text>

          <view class="notification-footer">
            <text class="notification-time">
              {{ formatDateTime(notification.createdAt) }}
            </text>

            <button
              v-if="!notification.read"
              class="mark-read-button"
              :disabled="
                markingId === notification.id
              "
              @click.stop="markNotificationRead(notification)"
            >
              {{
                markingId === notification.id
                  ? '处理中'
                  : '标记已读'
              }}
            </button>

            <text
              v-else
              class="read-label"
            >
              已读
            </text>
          </view>
        </view>
      </view>
    </view>

    <button
      v-if="
        notifications.length > 0 &&
        notifications.length < total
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

const readOptions = [
  {
    label: '全部',
    value: 'ALL'
  },
  {
    label: '未读',
    value: 'UNREAD'
  },
  {
    label: '已读',
    value: 'READ'
  }
]

const activeRead = ref('ALL')
const notifications = ref([])
const unreadCount = ref(0)

const total = ref(0)
const currentPage = ref(1)
const pageSize = 20

const loading = ref(false)
const loadingMore = ref(false)
const markingId = ref(null)
const markingAll = ref(false)
const errorText = ref('')

/**
 * 加载通知列表。
 */
async function loadNotifications(reset = true) {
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

    if (activeRead.value === 'UNREAD') {
      queryParts.push('read=false')
    }

    if (activeRead.value === 'READ') {
      queryParts.push('read=true')
    }

    const response = await request({
      url:
        `/api/notifications?${queryParts.join('&')}`,
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '消息加载失败'
      )
    }

    const rows = Array.isArray(
      response.data.rows
    )
      ? response.data.rows
      : []

    if (reset) {
      notifications.value = rows
      currentPage.value = 1
    } else {
      notifications.value.push(...rows)
      currentPage.value = requestedPage
    }

    total.value = Number(
      response.data.total || 0
    )
  } catch (error) {
    const message = getErrorMessage(
      error,
      '消息加载失败，请稍后重试'
    )

    if (reset) {
      errorText.value = message
    } else {
      showMessage(message)
    }
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

/**
 * 查询全部未读消息数量。
 */
async function loadUnreadCount() {
  try {
    const response = await request({
      url: '/api/notifications/unread-count',
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '未读数量加载失败'
      )
    }

    unreadCount.value = Number(
      response.data.count || 0
    )
  } catch (error) {
    unreadCount.value = 0
  }
}

/**
 * 切换全部、未读或已读消息。
 */
function selectReadStatus(value) {
  if (
    activeRead.value === value ||
    loading.value
  ) {
    return
  }

  activeRead.value = value
  loadNotifications(true)
}

/**
 * 标记一条通知为已读。
 */
async function markNotificationRead(notification) {
  if (
    notification.read ||
    markingId.value
  ) {
    return
  }

  markingId.value = notification.id

  try {
    const response = await request({
      url:
        `/api/notifications/${notification.id}/read`,
      method: 'PUT'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '标记已读失败'
      )
    }

    notification.read = true
    notification.readAt =
      response.data.readAt || null

    unreadCount.value = Math.max(
      0,
      unreadCount.value - 1
    )

    if (activeRead.value === 'UNREAD') {
      notifications.value =
        notifications.value.filter(
          (item) =>
            item.id !== notification.id
        )

      total.value = Math.max(
        0,
        total.value - 1
      )
    }
  } catch (error) {
    showMessage(
      getErrorMessage(
        error,
        '标记已读失败，请稍后重试'
      )
    )
  } finally {
    markingId.value = null
  }
}

/**
 * 二次确认全部标记已读。
 */
function confirmMarkAllRead() {
  if (markingAll.value) {
    return
  }

  uni.showModal({
    title: '全部标记已读',
    content: `确定将${unreadCount.value}条未读消息全部标记为已读吗？`,
    success: async (result) => {
      if (!result.confirm) {
        return
      }

      await markAllRead()
    }
  })
}

/**
 * 将当前用户的全部通知标记为已读。
 */
async function markAllRead() {
  markingAll.value = true

  try {
    const response = await request({
      url: '/api/notifications/read-all',
      method: 'PUT'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '全部标记已读失败'
      )
    }

    const updatedCount = Number(
      response.data.updatedCount || 0
    )

    unreadCount.value = 0

    uni.showToast({
      title:
        updatedCount > 0
          ? `已读${updatedCount}条消息`
          : '没有未读消息',
      icon: 'none'
    })

    await loadNotifications(true)
  } catch (error) {
    showMessage(
      getErrorMessage(
        error,
        '操作失败，请稍后重试'
      )
    )
  } finally {
    markingAll.value = false
  }
}

/**
 * 加载下一页通知。
 */
function loadMore() {
  if (
    loadingMore.value ||
    notifications.value.length >= total.value
  ) {
    return
  }

  loadNotifications(false)
}

/**
 * 同时刷新消息列表和未读数量。
 */
async function reloadPage() {
  await Promise.all([
    loadNotifications(true),
    loadUnreadCount()
  ])
}

/**
 * 根据通知类型返回图标。
 */
function notificationIcon(type) {
  return {
    REMINDER: '⏰',
    BUDGET_WARNING: '!',
    BUDGET_EXCEEDED: '!',
    SAVINGS_DUE: '◎',
    SAVINGS_BEHIND: '◎',
    CONSUMPTION_ANOMALY: '↗',
    AI_SUGGESTION: '✦'
  }[type] || '🔔'
}

/**
 * 返回通知图标的颜色样式。
 */
function notificationIconClass(type) {
  if (
    type === 'BUDGET_WARNING' ||
    type === 'BUDGET_EXCEEDED' ||
    type === 'CONSUMPTION_ANOMALY'
  ) {
    return 'warning-icon'
  }

  if (
    type === 'SAVINGS_DUE' ||
    type === 'SAVINGS_BEHIND'
  ) {
    return 'savings-icon'
  }

  if (type === 'AI_SUGGESTION') {
    return 'ai-icon'
  }

  return 'reminder-icon'
}

/**
 * 通知类型中文名称。
 */
function notificationTypeLabel(type) {
  return {
    REMINDER: '到期提醒',
    BUDGET_WARNING: '预算预警',
    BUDGET_EXCEEDED: '预算超支',
    SAVINGS_DUE: '目标即将到期',
    SAVINGS_BEHIND: '存钱进度落后',
    CONSUMPTION_ANOMALY: '消费异常',
    AI_SUGGESTION: '小芽建议'
  }[type] || '系统消息'
}

/**
 * 格式化通知时间。
 */
function formatDateTime(value) {
  if (!value) {
    return ''
  }

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return String(value)
  }

  const year = date.getFullYear()
  const month = String(
    date.getMonth() + 1
  ).padStart(2, '0')
  const day = String(
    date.getDate()
  ).padStart(2, '0')
  const hour = String(
    date.getHours()
  ).padStart(2, '0')
  const minute = String(
    date.getMinutes()
  ).padStart(2, '0')

  return `${year}-${month}-${day} ${hour}:${minute}`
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
 * 显示简单提示。
 */
function showMessage(message) {
  uni.showToast({
    title: message,
    icon: 'none'
  })
}

/**
 * 提取接口错误信息。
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
  reloadPage()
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
  gap: 18rpx;
  margin-bottom: 24rpx;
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
}

.page-title {
  color: #315c42;
  font-size: 36rpx;
  font-weight: 700;
}

.page-subtitle {
  margin-top: 5rpx;
  color: #8a968d;
  font-size: 21rpx;
}

.read-all-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 19rpx;
  border: none;
  border-radius: 29rpx;
  background: #e3f1dd;
  color: #417553;
  font-size: 21rpx;
  line-height: 58rpx;
}

.read-all-button::after {
  border: none;
}

.summary-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 26rpx 28rpx;
  border-radius: 22rpx;
  background: linear-gradient(
    135deg,
    #5c8d68,
    #83aa79
  );
  color: #ffffff;
}

.summary-label,
.summary-value {
  display: block;
}

.summary-label {
  font-size: 22rpx;
  opacity: 0.84;
}

.summary-value {
  margin-top: 4rpx;
  font-size: 46rpx;
  font-weight: 700;
}

.summary-icon {
  display: flex;
  width: 70rpx;
  height: 70rpx;
  align-items: center;
  justify-content: center;
  border-radius: 22rpx;
  background: rgba(255, 255, 255, 0.18);
  font-size: 34rpx;
}

.read-tabs {
  display: flex;
  gap: 10rpx;
  margin: 22rpx 0;
  padding: 8rpx;
  border-radius: 17rpx;
  background: #eaf2e8;
}

.read-tab {
  flex: 1;
  padding: 16rpx 8rpx;
  border-radius: 13rpx;
  color: #7d8d80;
  text-align: center;
  font-size: 23rpx;
}

.read-tab.active {
  background: #ffffff;
  color: #417553;
  font-weight: 600;
  box-shadow:
    0 4rpx 14rpx
    rgba(65, 117, 83, 0.08);
}

.notification-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.notification-card {
  display: flex;
  gap: 18rpx;
  padding: 25rpx;
  border: 1px solid #e4ece1;
  border-radius: 22rpx;
  background: #ffffff;
}

.notification-card.unread {
  border-color: #cfe2cb;
  background: #fbfef9;
}

.notification-icon {
  display: flex;
  width: 66rpx;
  height: 66rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border-radius: 20rpx;
  font-size: 28rpx;
  font-weight: 700;
}

.reminder-icon {
  background: #e5f3df;
  color: #417553;
}

.warning-icon {
  background: #fff0e2;
  color: #b56f43;
}

.savings-icon {
  background: #e8f0f7;
  color: #52718a;
}

.ai-icon {
  background: #f1eafa;
  color: #76579b;
}

.notification-content {
  min-width: 0;
  flex: 1;
}

.notification-heading,
.notification-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.notification-title {
  overflow: hidden;
  color: #405447;
  font-size: 26rpx;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.unread-dot {
  width: 13rpx;
  height: 13rpx;
  flex-shrink: 0;
  margin-left: 12rpx;
  border-radius: 50%;
  background: #e46f61;
}

.notification-type {
  display: block;
  margin-top: 5rpx;
  color: #79907e;
  font-size: 20rpx;
}

.notification-text {
  display: block;
  margin-top: 13rpx;
  color: #6f7e72;
  font-size: 22rpx;
  line-height: 1.65;
}

.notification-footer {
  margin-top: 18rpx;
}

.notification-time,
.read-label {
  color: #9aa39c;
  font-size: 19rpx;
}

.mark-read-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 16rpx;
  border: 1px solid #d6e4d4;
  border-radius: 24rpx;
  background: #ffffff;
  color: #417553;
  font-size: 19rpx;
  line-height: 46rpx;
}

.mark-read-button::after {
  border: none;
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
  font-size: 48rpx;
}

.empty-title {
  margin-top: 14rpx;
  color: #506957;
  font-size: 27rpx;
  font-weight: 600;
}

.empty-text {
  max-width: 520rpx;
  margin-top: 10rpx;
  font-size: 21rpx;
  line-height: 1.65;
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

button[disabled] {
  opacity: 0.65;
}
</style>
