<template>
  <view class="page">
    <view class="chat-header">
      <view class="assistant-info">
        <view class="assistant-avatar">🌱</view>

        <view>
          <text class="assistant-name">小芽助手</text>
          <text class="assistant-status">
            花钱、存钱，都可以问我
          </text>
        </view>
      </view>
      <view class="header-actions">
        <button
          class="history-button"
          :disabled="initializing"
          @click="openHistory"
        >
          历史
        </button>

        <button
          class="new-chat-button"
          :disabled="initializing || creating"
          @click="confirmNewChat"
        >
          新对话
        </button>
      </view>
    </view>

    <view class="context-summary">
      <view class="context-summary-copy">
        <text class="context-summary-label">对话依据</text>
        <view class="context-summary-value">
          <text>{{ formatMonthLabel(selectedMonth) }}账单</text>
          <text class="context-dot">·</text>
          <text class="context-goal-name">
            {{ selectedSavingsGoalIndex > 0 ? selectedSavingsGoalName : '未关联存钱目标' }}
          </text>
        </view>
      </view>
      <button
        class="context-edit-button"
        :disabled="sending || initializing"
        @click="contextEditorVisible = true"
      >
        调整
      </button>
    </view>

    <view
      v-if="contextEditorVisible"
      class="context-editor-mask"
      @click="contextEditorVisible = false"
    >
      <view class="context-editor" @click.stop>
        <view class="context-editor-header">
          <text class="context-editor-title">调整对话依据</text>
          <text class="context-editor-close" @click="contextEditorVisible = false">×</text>
        </view>

        <picker
          mode="date"
          fields="month"
          :value="selectedMonth"
          @change="onMonthChange"
        >
          <view class="context-editor-row">
            <view>
              <text class="context-editor-label">分析月份</text>
              <text class="context-editor-value">{{ formatMonthLabel(selectedMonth) }}</text>
            </view>
            <text class="context-row-action">更换</text>
          </view>
        </picker>

        <picker
          mode="selector"
          :range="savingsGoalOptions"
          range-key="name"
          :value="selectedSavingsGoalIndex"
          @change="onSavingsGoalChange"
        >
          <view class="context-editor-row">
            <view>
              <text class="context-editor-label">存钱目标</text>
              <text class="context-editor-value">{{ selectedSavingsGoalName }}</text>
            </view>
            <text class="context-row-action">{{ selectedSavingsGoalIndex > 0 ? '更换' : '选择' }}</text>
          </view>
        </picker>

        <button class="context-done-button" @click="contextEditorVisible = false">
          完成
        </button>
      </view>
    </view>

    <view v-if="initializing" class="state">
      正在叫醒小芽...
    </view>

    <view v-else-if="errorText" class="state">
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="initializeChat"
      >
        重新加载
      </button>
    </view>

    <scroll-view
      v-else
      class="message-scroll"
      scroll-y
      :scroll-into-view="scrollTarget"
      :show-scrollbar="false"
    >
      <view class="message-list">
        <view
          v-if="messages.length === 0"
          class="message-row assistant-row"
        >
          <view class="message-avatar">芽</view>

          <view class="message-bubble assistant-bubble">
            <text class="message-text">
              嗨，我是小芽 🌱 你可以问我这个月钱花去了哪里、预算够不够，或者怎么更轻松地完成存钱目标。
            </text>
          </view>
        </view>

        <view
          v-for="message in messages"
          :key="message.id"
          :class="[
            'message-row',
            message.role === 'USER'
              ? 'user-row'
              : 'assistant-row'
          ]"
        >
          <view
            v-if="message.role === 'ASSISTANT'"
            class="message-avatar"
          >
            芽
          </view>

          <view
            :class="[
              'message-bubble',
              message.role === 'USER'
                ? 'user-bubble'
                : 'assistant-bubble'
            ]"
          >
            <text class="message-text">
              {{ message.content }}
            </text>
          </view>
        </view>

        <view
          v-if="sending"
          class="message-row assistant-row"
        >
          <view class="message-avatar">芽</view>

          <view class="message-bubble assistant-bubble typing-bubble">
            <text class="typing-dot">●</text>
            <text class="typing-dot second">●</text>
            <text class="typing-dot third">●</text>
          </view>
        </view>

        <view id="chat-bottom" class="chat-bottom"></view>
      </view>
    </scroll-view>
	<view
	  v-if="historyVisible"
	  class="history-mask"
	  @click="closeHistory"
	>
	  <view
	    class="history-panel"
	    @click.stop
	  >
	    <view class="history-header">
	      <view>
	        <text class="history-title">历史对话</text>
	        <text class="history-subtitle">
	          选择以前聊过的话题
	        </text>
	      </view>

	      <text
	        class="history-close"
	        @click="closeHistory"
	      >
	        ×
	      </text>
	    </view>

	    <view
	      v-if="historyLoading"
	      class="history-state"
	    >
	      正在加载...
	    </view>

	    <view
	      v-else-if="historySessions.length === 0"
	      class="history-state"
	    >
	      暂无历史对话
	    </view>

	    <scroll-view
	      v-else
	      class="history-list"
	      scroll-y
	    >
	      <view
	        v-for="session in historySessions"
	        :key="session.id"
	        :class="[
	          'history-item',
	          {
	            active:
	              Number(session.id) ===
	              Number(sessionId)
	          }
	        ]"
	        @click="selectHistorySession(session)"
	      >
	        <view class="history-item-icon">✦</view>

	        <view class="history-item-content">
	          <text class="history-item-title">
	            {{ session.title }}
	          </text>

	          <text class="history-item-time">
	            {{ formatSessionTime(session.lastMessageAt) }}
	          </text>
	        </view>

	        <text
	          v-if="
	            Number(session.id) ===
	            Number(sessionId)
	          "
	          class="current-label"
	        >
	          当前
	        </text>
	      </view>
	    </scroll-view>
	  </view>
	</view>

    <view class="composer">
      <textarea
        v-model="inputText"
        class="message-input"
        placeholder="问问小芽吧..."
        placeholder-class="input-placeholder"
        :maxlength="2000"
        :disabled="initializing || sending"
        auto-height
        confirm-type="send"
        @confirm="sendMessage"
      />

      <button
        class="send-button"
        :disabled="!canSend"
        @click="sendMessage"
      >
        {{ sending ? '思考中' : '发送' }}
      </button>
    </view>

    <BottomNav active-page="assistant" />
  </view>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'
import BottomNav from '../../components/BottomNav.vue'
/**
 * 获取当前月份，格式为YYYY-MM。
 */
function getCurrentMonth() {
  const now = new Date()

  const month = String(
    now.getMonth() + 1
  ).padStart(2, '0')

  return `${now.getFullYear()}-${month}`
}

const sessionId = ref(null)
const messages = ref([])
const inputText = ref('')
const scrollTarget = ref('')

/**
 * 当前准备交给AI分析的月份。
 *
 * 默认使用用户设备的当前月份。
 */
const selectedMonth = ref(getCurrentMonth())
/**
 * 当前用户可以用于AI分析的存钱目标。
 */
const savingsGoals = ref([])

/**
 * 当前在目标选择器中的位置。
 *
 * 0固定代表“不关联存钱目标”。
 */
const selectedSavingsGoalIndex = ref(0)

/**
 * 在真实目标前增加一个“不关联”选项。
 */
const savingsGoalOptions = computed(() => {
  return [
    {
      id: null,
      name: '不关联存钱目标'
    },
    ...savingsGoals.value
  ]
})

/**
 * 当前选中的存钱目标ID。
 */
const selectedSavingsGoalId = computed(() => {
  const option =
    savingsGoalOptions.value[
      selectedSavingsGoalIndex.value
    ]

  return option && option.id
    ? option.id
    : null
})

/**
 * 当前选中的目标名称。
 */
const selectedSavingsGoalName = computed(() => {
  const option =
    savingsGoalOptions.value[
      selectedSavingsGoalIndex.value
    ]

  return option
    ? option.name
    : '不关联存钱目标'
})
const initializing = ref(false)
const creating = ref(false)
const sending = ref(false)
const errorText = ref('')
const historyVisible = ref(false)
const contextEditorVisible = ref(false)
const historyLoading = ref(false)
const historySessions = ref([])

const canSend = computed(() => {
  return (
    !initializing.value &&
    !sending.value &&
    sessionId.value &&
    inputText.value.trim().length > 0
  )
})
/**
 * 打开历史记录弹层。
 */
async function openHistory() {
  historyVisible.value = true
  historyLoading.value = true

  try {
    const response = await request({
      url: '/api/ai/chat/sessions?page=1&pageSize=100',
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '历史对话加载失败'
      )
    }

    historySessions.value =
      response.data.rows || []
  } catch (error) {
    uni.showToast({
      title: getErrorMessage(
        error,
        '历史对话加载失败'
      ),
      icon: 'none'
    })

    historySessions.value = []
  } finally {
    historyLoading.value = false
  }
}

/**
 * 关闭历史记录弹层。
 */
function closeHistory() {
  historyVisible.value = false
}

/**
 * 切换到一项历史会话。
 */
async function selectHistorySession(session) {
  if (
    Number(session.id) ===
    Number(sessionId.value)
  ) {
    closeHistory()
    return
  }

  historyVisible.value = false
  initializing.value = true
  errorText.value = ''

  try {
    sessionId.value = session.id
    messages.value = []

    await loadMessages()
  } catch (error) {
    errorText.value = getErrorMessage(
      error,
      '聊天记录加载失败，请稍后重试'
    )
  } finally {
    initializing.value = false
  }
}

/**
 * 格式化会话更新时间。
 */
function formatSessionTime(value) {
  if (!value) {
    return '刚刚'
  }

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return value
  }

  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}
/**
 * 加载当前用户正在进行的存钱目标。
 */
async function loadSavingsGoals() {
  try {
    const response = await request({
      url:
        '/api/savings/goals' +
        '?status=ACTIVE&page=1&pageSize=100',
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '存钱目标加载失败'
      )
    }

    savingsGoals.value =
      Array.isArray(response.data.rows)
        ? response.data.rows
        : []

    /*
     * 数据重新加载后恢复为“不关联”，
     * 防止原索引超出新列表范围。
     */
    selectedSavingsGoalIndex.value = 0
  } catch (error) {
    savingsGoals.value = []
    selectedSavingsGoalIndex.value = 0

    /*
     * 存钱目标加载失败不影响普通聊天，
     * 只给出轻量提示。
     */
    uni.showToast({
      title: getErrorMessage(
        error,
        '存钱目标加载失败'
      ),
      icon: 'none'
    })
  }
}

/**
 * 切换当前用于分析的存钱目标。
 */
function onSavingsGoalChange(event) {
  const index = Number(event.detail.value)

  selectedSavingsGoalIndex.value =
    Number.isNaN(index)
      ? 0
      : index
}
/**
 * 初始化聊天。
 *
 * 优先打开最近使用的会话；
 * 没有历史会话时自动创建一个。
 */
async function initializeChat() {
  initializing.value = true
  errorText.value = ''

  try {
    const response = await request({
      url: '/api/ai/chat/sessions?page=1&pageSize=1',
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '聊天会话加载失败'
      )
    }

    const recentSession =
      Array.isArray(response.data.rows)
        ? response.data.rows[0]
        : null

    if (recentSession) {
      sessionId.value = recentSession.id
    } else {
      sessionId.value = await createSession()
    }

    await loadMessages()
  } catch (error) {
    errorText.value = getErrorMessage(
      error,
      '小芽暂时没有醒来，请稍后重试'
    )
  } finally {
    initializing.value = false
  }
}

/**
 * 创建新的空会话，并返回会话ID。
 */
async function createSession() {
  const response = await request({
    url: '/api/ai/chat/sessions',
    method: 'POST',
    data: {}
  })

  if (
    response.code !== 1 ||
    !response.data ||
    !response.data.id
  ) {
    throw new Error(
      response.msg || '新对话创建失败'
    )
  }

  return response.data.id
}

/**
 * 加载当前会话中的历史消息。
 */
async function loadMessages() {
  if (!sessionId.value) {
    return
  }

  const response = await request({
    url:
      `/api/ai/chat/sessions/${sessionId.value}` +
      '/messages?page=1&pageSize=100',
    method: 'GET'
  })

  if (response.code !== 1 || !response.data) {
    throw new Error(
      response.msg || '聊天记录加载失败'
    )
  }

  messages.value = response.data.rows || []

  await scrollToBottom()
}

/**
 * 确认是否开始一个新对话。
 */
function confirmNewChat() {
  if (creating.value) {
    return
  }

  if (messages.value.length === 0) {
    startNewChat()
    return
  }

  uni.showModal({
    title: '开始新对话',
    content:
      '当前聊天记录会继续保留，确定开始一个新的话题吗？',
    success: (result) => {
      if (result.confirm) {
        startNewChat()
      }
    }
  })
}

/**
 * 创建新会话并清空当前聊天界面。
 */
async function startNewChat() {
  creating.value = true

  try {
	sessionId.value = await createSession()
	messages.value = []
	inputText.value = ''
	selectedMonth.value = getCurrentMonth()
	selectedSavingsGoalIndex.value = 0

    uni.showToast({
      title: '新对话已创建',
      icon: 'success'
    })

    await scrollToBottom()
  } catch (error) {
    uni.showToast({
      title: getErrorMessage(
        error,
        '新对话创建失败'
      ),
      icon: 'none'
    })
  } finally {
    creating.value = false
  }
}
/**
 * 用户选择新的分析月份。
 */
function onMonthChange(event) {
  const value = event.detail.value

  if (value) {
    selectedMonth.value = value
  }
}

/**
 * 将YYYY-MM转换成容易阅读的中文。
 */
function formatMonthLabel(value) {
  if (!value || !value.includes('-')) {
    return '选择月份'
  }

  const [year, month] = value.split('-')

  return `${year}年${Number(month)}月`
}

/**
 * 发送用户问题并取得AI回复。
 */
async function sendMessage() {
  const content = inputText.value.trim()

  if (!content || !canSend.value) {
    return
  }

  const requestId = createRequestId()

  /*
   * 先把用户消息临时显示出来，
   * 不需要等待大模型返回后才看到自己的问题。
   */
  const temporaryId = `temporary-${requestId}`

  messages.value.push({
    id: temporaryId,
    role: 'USER',
    content
  })

  inputText.value = ''
  sending.value = true

  await scrollToBottom()

  try {
    const response = await request({
      url:
        `/api/ai/chat/sessions/${sessionId.value}` +
        '/messages',
      method: 'POST',
	data: {
	  requestId,
	  content,
	  month: selectedMonth.value,
	  savingsGoalId: selectedSavingsGoalId.value
	}
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '小芽回复失败'
      )
    }

    /*
     * 删除临时消息，换成数据库真正保存的消息。
     */
    messages.value = messages.value.filter(
      (message) => message.id !== temporaryId
    )

    messages.value.push(
      response.data.userMessage,
      response.data.assistantMessage
    )

    await scrollToBottom()
  } catch (error) {
    /*
     * 发送失败时删除临时消息，
     * 并把输入内容还给用户，方便重新发送。
     */
    messages.value = messages.value.filter(
      (message) => message.id !== temporaryId
    )

    inputText.value = content

    uni.showToast({
      title: getErrorMessage(
        error,
        '消息发送失败，请重试'
      ),
      icon: 'none'
    })
  } finally {
    sending.value = false
    await scrollToBottom()
  }
}

/**
 * 为每一个新问题生成新的UUID。
 *
 * 用户不需要看见或手动输入requestId。
 */
function createRequestId() {
  if (
    typeof globalThis !== 'undefined' &&
    globalThis.crypto &&
    typeof globalThis.crypto.randomUUID === 'function'
  ) {
    return globalThis.crypto.randomUUID()
  }

  /*
   * 某些App环境没有crypto.randomUUID，
   * 使用兼容方式生成标准UUID。
   */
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

/**
 * 将聊天区域滚动到最新消息。
 */
async function scrollToBottom() {
  scrollTarget.value = ''

  await nextTick()

  scrollTarget.value = 'chat-bottom'
}

/**
 * 统一取得后端或JavaScript错误信息。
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

onLoad(() => {
  initializeChat()
  loadSavingsGoals()
})
</script>

<style>
page {
  height: 100%;
  overflow: hidden;
  background: #f7faf4;
}

.page {
  display: flex;
  height: 100vh;
  box-sizing: border-box;
  flex-direction: column;
  padding: 28rpx 28rpx 280rpx;
}

.chat-header {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
}

.assistant-info {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 18rpx;
}

.assistant-avatar {
  display: flex;
  width: 76rpx;
  height: 76rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border-radius: 26rpx;
  background: #d9efcc;
  font-size: 38rpx;
}

.assistant-name,
.assistant-status {
  display: block;
}

.assistant-name {
  color: #315c42;
  font-size: 32rpx;
  font-weight: 700;
}

.assistant-status {
  margin-top: 5rpx;
  color: #8a968d;
  font-size: 21rpx;
}

.new-chat-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 22rpx;
  border: 1px solid #d7e5d5;
  border-radius: 14rpx;
  background: #ffffff;
  color: #417553;
  font-size: 23rpx;
  line-height: 64rpx;
}

.context-tip {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  margin-top: 24rpx;
  padding: 18rpx 20rpx;
  border-radius: 16rpx;
  background: #f1f7ed;
  color: #617265;
}
.goal-selector {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  margin-top: 12rpx;
  padding: 18rpx 20rpx;
  border: 1px solid #e4ece1;
  border-radius: 16rpx;
  background: #ffffff;
  color: #617265;
}

.goal-value {
  display: flex;
  min-width: 0;
  max-width: 270rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: flex-end;
  gap: 8rpx;
  color: #417553;
  font-size: 22rpx;
  font-weight: 600;
}

.goal-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.context-left {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 12rpx;
}

.context-icon {
  flex-shrink: 0;
  color: #417553;
}

.context-title,
.context-description {
  display: block;
}

.context-title {
  color: #506957;
  font-size: 22rpx;
  font-weight: 600;
}

.context-description {
  margin-top: 3rpx;
  color: #8a968d;
  font-size: 19rpx;
}

.month-value {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 8rpx;
  color: #417553;
  font-size: 22rpx;
  font-weight: 600;
}

.month-arrow {
  font-size: 22rpx;
}

.message-scroll {
  min-height: 0;
  flex: 1;
  margin-top: 22rpx;
}

.message-list {
  padding-bottom: 30rpx;
}

.message-row {
  display: flex;
  width: 100%;
  box-sizing: border-box;
  align-items: flex-start;
  gap: 12rpx;
  margin-bottom: 24rpx;
}

.user-row {
  justify-content: flex-end;
}

.assistant-row {
  justify-content: flex-start;
}

.message-avatar {
  display: flex;
  width: 54rpx;
  height: 54rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border-radius: 18rpx;
  background: #d9efcc;
  color: #417553;
  font-size: 22rpx;
  font-weight: 700;
}

.message-bubble {
  max-width: 76%;
  box-sizing: border-box;
  padding: 20rpx 24rpx;
  font-size: 26rpx;
  line-height: 1.65;
  word-break: break-word;
}

.assistant-bubble {
  border: 1px solid #e2ece0;
  border-radius: 8rpx 24rpx 24rpx 24rpx;
  background: #ffffff;
  color: #405447;
}

.user-bubble {
  border-radius: 24rpx 8rpx 24rpx 24rpx;
  background: #417553;
  color: #ffffff;
}

.message-text {
  white-space: pre-wrap;
}

.typing-bubble {
  display: flex;
  gap: 8rpx;
  padding-top: 24rpx;
  padding-bottom: 24rpx;
}

.typing-dot {
  color: #8aaa91;
  font-size: 14rpx;
  animation: typing 1.2s infinite;
}

.typing-dot.second {
  animation-delay: 0.2s;
}

.typing-dot.third {
  animation-delay: 0.4s;
}

.chat-bottom {
  height: 2rpx;
}

.state {
  flex: 1;
  padding: 80rpx 20rpx;
  color: #8a968d;
  text-align: center;
  font-size: 25rpx;
}

.retry-button {
  margin: 28rpx auto 0;
  border: 1px solid #d7e5d5;
  border-radius: 14rpx;
  background: #ffffff;
  color: #417553;
  font-size: 24rpx;
}

.composer {
  position: fixed;
  right: 0;
  bottom: calc(102rpx + env(safe-area-inset-bottom));
  left: 0;
  z-index: 90;
  display: flex;
  align-items: flex-end;
  gap: 16rpx;
  padding: 18rpx 28rpx;
  border-top: 1px solid #e7efe5;
  background: rgba(247, 250, 244, 0.98);
}

.message-input {
  min-height: 72rpx;
  max-height: 180rpx;
  flex: 1;
  box-sizing: border-box;
  padding: 18rpx 22rpx;
  border: 1px solid #dce7da;
  border-radius: 22rpx;
  background: #ffffff;
  color: #405447;
  font-size: 25rpx;
  line-height: 1.45;
}

.input-placeholder {
  color: #a7b0a8;
}

.send-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 24rpx;
  border-radius: 18rpx;
  background: #417553;
  color: #ffffff;
  font-size: 24rpx;
  line-height: 72rpx;
}

.send-button[disabled] {
  background: #b8c8ba;
  color: #f5f7f5;
}

.new-chat-button::after,
.retry-button::after,
.send-button::after {
  border: none;
}
.header-actions {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 12rpx;
}

.history-button {
  margin: 0;
  padding: 0 20rpx;
  border: none;
  border-radius: 14rpx;
  background: transparent;
  color: #6d7f71;
  font-size: 23rpx;
  line-height: 64rpx;
}

.history-mask {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 300;
  display: flex;
  align-items: flex-end;
  background: rgba(37, 52, 41, 0.35);
}

.history-panel {
  width: 100%;
  max-height: 68vh;
  box-sizing: border-box;
  padding: 30rpx 28rpx calc(
    30rpx + env(safe-area-inset-bottom)
  );
  border-radius: 32rpx 32rpx 0 0;
  background: #f7faf4;
}

.history-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.history-title,
.history-subtitle {
  display: block;
}

.history-title {
  color: #315c42;
  font-size: 32rpx;
  font-weight: 700;
}

.history-subtitle {
  margin-top: 6rpx;
  color: #8a968d;
  font-size: 22rpx;
}

.history-close {
  padding: 0 12rpx;
  color: #7f8d81;
  font-size: 48rpx;
  line-height: 1;
}

.history-list {
  max-height: 52vh;
}

.history-item {
  display: flex;
  align-items: center;
  gap: 18rpx;
  margin-bottom: 14rpx;
  padding: 22rpx;
  border: 1px solid #e3ece1;
  border-radius: 18rpx;
  background: #ffffff;
}

.history-item.active {
  border-color: #9ec89f;
  background: #f1f7ed;
}

.history-item-icon {
  display: flex;
  width: 58rpx;
  height: 58rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border-radius: 18rpx;
  background: #f1f7ed;
  color: #417553;
}

.history-item-content {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 7rpx;
}

.history-item-title {
  overflow: hidden;
  color: #405447;
  font-size: 25rpx;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.history-item-time {
  color: #9aa59c;
  font-size: 21rpx;
}

.current-label {
  flex-shrink: 0;
  color: #417553;
  font-size: 21rpx;
}

.history-state {
  padding: 70rpx 20rpx;
  color: #8a968d;
  text-align: center;
  font-size: 24rpx;
}

.history-button::after {
  border: none;
}

/* 聊天页：上下文轻量化，尽量把空间留给对话。 */
.page {
  background: #fafbfa;
}

.chat-header {
  padding-bottom: 18rpx;
  border-bottom: 1px solid #ecefec;
}

.assistant-avatar {
  width: 64rpx;
  height: 64rpx;
  border-radius: 20rpx;
  background: #f1f7ed;
  font-size: 30rpx;
}

.assistant-name {
  color: #334038;
  font-size: 29rpx;
  font-weight: 650;
}

.assistant-status {
  color: #909993;
  font-size: 19rpx;
}

.context-toolbar {
  display: flex;
  flex-shrink: 0;
  gap: 10rpx;
  margin-top: 14rpx;
  overflow: hidden;
}

.context-picker {
  min-width: 0;
  flex: 0 1 auto;
}

.goal-picker {
  flex: 1;
}

.context-chip {
  display: flex;
  min-width: 0;
  height: 56rpx;
  align-items: center;
  gap: 7rpx;
  padding: 0 16rpx;
  border: 1px solid #e2e7e2;
  border-radius: 16rpx;
  background: #ffffff;
  color: #5f6d64;
  font-size: 20rpx;
}

.chip-label {
  flex-shrink: 0;
  color: #99a19c;
}

.chip-value {
  min-width: 0;
  overflow: hidden;
  color: #4f5e54;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chip-action {
  flex-shrink: 0;
  padding: 6rpx 10rpx;
  border-radius: 9rpx;
  background: #f1f7ed;
  color: #68786e;
  font-size: 17rpx;
  font-weight: 500;
}

/* 对话依据默认合并为一条摘要，需要时再进入设置面板。 */
.context-summary {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  margin-top: 14rpx;
  padding: 13rpx 15rpx;
  border-radius: 14rpx;
  background: #f1f7ed;
}

.context-summary-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 3rpx;
}

.context-summary-label {
  color: #8a968e;
  font-size: 17rpx;
}

.context-summary-value {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 7rpx;
  color: #46564b;
  font-size: 20rpx;
}

.context-dot {
  color: #9da79f;
}

.context-goal-name {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.context-edit-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 13rpx;
  border: 0;
  background: transparent;
  color: #526f49;
  font-size: 20rpx;
  line-height: 48rpx;
}

.context-edit-button::after,
.context-done-button::after {
  border: 0;
}

.context-editor-mask {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 360;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32rpx;
  background: rgba(39, 48, 42, 0.34);
}

.context-editor {
  width: 100%;
  max-width: 480px;
  padding: 26rpx;
  border-radius: 22rpx;
  background: #ffffff;
}

.context-editor-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 15rpx;
}

.context-editor-title {
  color: #34443c;
  font-size: 28rpx;
  font-weight: 630;
}

.context-editor-close {
  padding: 3rpx 8rpx;
  color: #89938c;
  font-size: 39rpx;
  line-height: 1;
}

.context-editor-row {
  display: flex;
  min-height: 78rpx;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  border-bottom: 1px solid #e6ece2;
}

.context-editor-row > view {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 3rpx;
}

.context-editor-label,
.context-editor-value {
  display: block;
}

.context-editor-label {
  color: #929d96;
  font-size: 18rpx;
}

.context-editor-value {
  overflow: hidden;
  color: #46564b;
  font-size: 22rpx;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.context-row-action {
  flex-shrink: 0;
  color: #526f49;
  font-size: 19rpx;
}

.context-done-button {
  display: block;
  min-width: 176rpx;
  margin: 24rpx 0 0 auto;
  padding: 0 28rpx;
  border: 0;
  border-radius: 13rpx;
  background: #a9c98f;
  color: #2e4229;
  font-size: 22rpx;
  line-height: 66rpx;
}

@media (max-width: 600px) {
  .context-editor-mask {
    align-items: flex-end;
    padding: 0;
  }

  .context-editor {
    max-width: none;
    padding: 28rpx 26rpx calc(28rpx + env(safe-area-inset-bottom));
    border-radius: 26rpx 26rpx 0 0;
  }
}

.message-scroll {
  margin-top: 18rpx;
}

.message-row {
  margin-bottom: 28rpx;
}

.message-avatar {
  width: 46rpx;
  height: 46rpx;
  border-radius: 15rpx;
  background: #f1f7ed;
  color: #5e7667;
  font-size: 19rpx;
}

.message-bubble {
  max-width: 80%;
  padding: 18rpx 22rpx;
  font-size: 25rpx;
  line-height: 1.62;
}

.assistant-bubble {
  border: 0;
  border-radius: 6rpx 20rpx 20rpx 20rpx;
  background: #ffffff;
  color: #3f4b44;
  box-shadow: 0 2rpx 10rpx rgba(48, 62, 53, 0.045);
}

.user-bubble {
  border-radius: 20rpx 6rpx 20rpx 20rpx;
  background: #a9c98f;
  color: #2e4229;
}

.composer {
  right: 50%;
  left: auto;
  width: 100%;
  max-width: 720px;
  transform: translateX(50%);
  padding: 16rpx 24rpx;
  border-top-color: #e8ece8;
  background: rgba(250, 251, 250, 0.98);
}

.message-input {
  border-color: #e0e5e0;
  border-radius: 18rpx;
  font-size: 24rpx;
}

.send-button {
  border-radius: 16rpx;
  background: #a9c98f;
  color: #2e4229;
}

@media (max-width: 380px) {
  .assistant-status {
    display: none;
  }

  .header-actions {
    gap: 4rpx;
  }

  .history-button,
  .new-chat-button {
    padding: 0 14rpx;
  }
}

@keyframes typing {
  0%,
  60%,
  100% {
    opacity: 0.3;
    transform: translateY(0);
  }

  30% {
    opacity: 1;
    transform: translateY(-5rpx);
  }
}
</style>
