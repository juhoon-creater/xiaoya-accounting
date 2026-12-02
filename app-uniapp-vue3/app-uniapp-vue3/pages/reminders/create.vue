<template>
  <view class="page">
    <view class="top-bar">
      <view
        class="back-button"
        @click="goBack"
      >
        ‹
      </view>

      <view>
        <text class="page-title">
          {{ isEditing ? '管理提醒' : '新建提醒' }}
        </text>

        <text class="page-subtitle">
          {{
            isEditing
              ? '修改提醒内容和状态'
              : '提前记住下一笔重要支出'
          }}
        </text>
      </view>
    </view>

    <view class="form-card">
      <view class="form-item">
        <text class="form-label">
          提醒类型
        </text>

        <view class="type-tabs">
          <view
            :class="[
              'type-tab',
              {
                active:
                  form.reminderType === 'RENEWAL'
              }
            ]"
            @click="selectReminderType('RENEWAL')"
          >
            <text class="type-icon">↻</text>
            <text>续费提醒</text>
          </view>

          <view
            :class="[
              'type-tab',
              'expense-tab',
              {
                active:
                  form.reminderType === 'FIXED_EXPENSE'
              }
            ]"
            @click="selectReminderType('FIXED_EXPENSE')"
          >
            <text class="type-icon">¥</text>
            <text>固定支出</text>
          </view>
        </view>
      </view>

      <view class="form-item">
        <text class="form-label">
          提醒名称
        </text>

        <input
          v-model="form.title"
          class="form-input"
          maxlength="100"
          :placeholder="
            form.reminderType === 'RENEWAL'
              ? '例如：视频会员续费'
              : '例如：每月房租'
          "
          placeholder-class="input-placeholder"
        />
      </view>

      <view class="form-item">
        <view class="label-row">
          <text class="form-label">
            金额
          </text>

          <text class="optional-label">
            选填
          </text>
        </view>

        <view class="money-input">
          <text class="money-symbol">¥</text>

          <input
            v-model="form.amount"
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
          下一次日期
        </text>

        <picker
          mode="date"
          :value="form.nextDueDate"
          :start="today"
          @change="changeDueDate"
        >
          <view class="picker-value">
            <text>{{ form.nextDueDate }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>

      <view class="form-item">
        <text class="form-label">
          重复周期
        </text>

        <picker
          mode="selector"
          :range="repeatOptions"
          range-key="label"
          :value="repeatIndex"
          @change="changeRepeatType"
        >
          <view class="picker-value">
            <text>
              {{ repeatOptions[repeatIndex].label }}
            </text>

            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>

      <view class="form-item">
        <text class="form-label">
          提前几天提醒
        </text>

        <view class="days-input">
          <input
            v-model="form.remindDaysBefore"
            class="days-value"
            type="number"
            maxlength="3"
            placeholder="0"
            placeholder-class="input-placeholder"
          />

          <text class="days-unit">
            天
          </text>
        </view>

        <text class="form-tip">
          填写0表示到期当天提醒，最多提前365天。
        </text>
      </view>

      <view class="form-item">
        <text class="form-label">
          提醒时间
        </text>

        <picker
          mode="time"
          :value="form.remindTime"
          @change="changeRemindTime"
        >
          <view class="picker-value">
            <text>{{ form.remindTime }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>

      <view class="form-item last-item">
        <view class="label-row">
          <text class="form-label">
            备注
          </text>

          <text class="optional-label">
            选填
          </text>
        </view>

        <textarea
          v-model="form.remark"
          class="remark-input"
          maxlength="500"
          placeholder="例如：到期前确认是否继续续费"
          placeholder-class="input-placeholder"
        />

        <text class="word-count">
          {{ form.remark.length }}/500
        </text>
      </view>
    </view>

    <view class="tip-card">
      <text class="tip-icon">⏰</text>

      <text class="tip-text">
        提醒到期后，系统会根据重复周期计算下一次日期。选择“不重复”时，只提醒一次。
      </text>
    </view>

    <button
      class="save-button"
      :disabled="submitting"
      @click="submitReminder"
    >
      {{
        submitting
          ? '正在保存...'
          : isEditing
            ? '保存修改'
            : '创建提醒'
      }}
    </button>
	<view
	  v-if="isEditing"
	  class="management-card"
	>
	  <text class="management-title">
	    提醒状态
	  </text>

	  <text class="management-description">
	    当前状态：{{ statusLabel(form.status) }}。暂停后不会继续生成新的提醒通知。
	  </text>

	  <button
	    v-if="form.status !== 'COMPLETED'"
	    class="status-button"
	    :disabled="statusChanging"
	    @click="confirmStatusChange"
	  >
	    {{
	      statusChanging
	        ? '正在处理...'
	        : form.status === 'ACTIVE'
	          ? '暂停提醒'
	          : '恢复提醒'
	    }}
	  </button>
	</view>

	<view
	  v-if="isEditing"
	  class="danger-card"
	>
	  <text class="danger-title">
	    删除提醒
	  </text>

	  <text class="danger-description">
	    删除后，这条提醒将不再显示。
	  </text>

	  <button
	    class="delete-button"
	    :disabled="deleting"
	    @click="confirmDelete"
	  >
	    {{
	      deleting
	        ? '正在删除...'
	        : '删除这条提醒'
	    }}
	  </button>
	</view>
  </view>
</template>

<script setup>
import {
  computed,
  reactive,
  ref
} from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

const repeatOptions = [
  {
    label: '不重复',
    value: 'NONE'
  },
  {
    label: '每周',
    value: 'WEEKLY'
  },
  {
    label: '每月',
    value: 'MONTHLY'
  },
  {
    label: '每年',
    value: 'YEARLY'
  }
]

const today = formatDate(new Date())

const reminderId = ref(null)
const isEditing = ref(false)
const submitting = ref(false)
const statusChanging = ref(false)
const deleting = ref(false)

const form = reactive({
  reminderType: 'RENEWAL',
  title: '',
  amount: '',
  nextDueDate: getDefaultDueDate(),
  remindDaysBefore: '3',
  remindTime: '09:00',
  repeatType: 'MONTHLY',
  remark: '',
  status: 'ACTIVE'
})

const repeatIndex = computed(() => {
  const index = repeatOptions.findIndex(
    (item) =>
      item.value === form.repeatType
  )

  return index >= 0 ? index : 0
})

/**
 * 接收提醒ID。
 *
 * 有ID时进入编辑模式，
 * 没有ID时保持新建模式。
 */
onLoad((options) => {
  if (!options.id) {
    return
  }

  const id = Number(options.id)

  if (
    !Number.isInteger(id) ||
    id <= 0
  ) {
    showMessage('提醒参数不正确')
    return
  }

  reminderId.value = id
  isEditing.value = true
  loadReminder()
})

/**
 * 查询提醒详情并回填表单。
 */
async function loadReminder() {
  try {
    const response = await request({
      url: `/api/reminders/${reminderId.value}`,
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '提醒详情加载失败'
      )
    }

    fillForm(response.data)
  } catch (error) {
    showMessage(
      getErrorMessage(
        error,
        '提醒详情加载失败'
      )
    )
  }
}

/**
 * 将后端提醒数据填入表单。
 */
function fillForm(reminder) {
  form.reminderType =
    reminder.reminderType || 'RENEWAL'

  form.title = reminder.title || ''
  form.amount = reminder.amount || ''
  form.nextDueDate =
    reminder.nextDueDate || today

  form.remindDaysBefore = String(
    reminder.remindDaysBefore ?? 0
  )

  form.remindTime = reminder.remindTime
    ? String(reminder.remindTime).slice(0, 5)
    : '09:00'

  form.repeatType =
    reminder.repeatType || 'NONE'

  form.remark = reminder.remark || ''
  form.status = reminder.status || 'ACTIVE'
}

/**
 * 默认日期设为七天后。
 */
function getDefaultDueDate() {
  const date = new Date()
  date.setDate(date.getDate() + 7)

  return formatDate(date)
}

/**
 * 格式化本地日期。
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
 * 选择提醒类型。
 */
function selectReminderType(type) {
  form.reminderType = type
}

/**
 * 修改下一次日期。
 */
function changeDueDate(event) {
  form.nextDueDate = event.detail.value
}

/**
 * 修改重复周期。
 */
function changeRepeatType(event) {
  const index = Number(event.detail.value)
  const option = repeatOptions[index]

  if (option) {
    form.repeatType = option.value
  }
}

/**
 * 修改提醒时间。
 */
function changeRemindTime(event) {
  form.remindTime = event.detail.value
}

/**
 * 校验提醒表单。
 */
function validateForm() {
  const title = form.title.trim()
  const amountText =
    String(form.amount).trim()
  const daysText =
    String(form.remindDaysBefore).trim()

  const amountPattern =
    /^(0|[1-9][0-9]{0,9})(\.[0-9]{1,2})?$/

  if (!title) {
    showMessage('请填写提醒名称')
    return false
  }

  if (title.length > 100) {
    showMessage('提醒名称不能超过100个字符')
    return false
  }

  if (
    amountText &&
    (
      !amountPattern.test(amountText) ||
      Number(amountText) <= 0
    )
  ) {
    showMessage('请输入正确的金额')
    return false
  }

  if (!form.nextDueDate) {
    showMessage('请选择下一次日期')
    return false
  }

  if (
    !/^\d+$/.test(daysText) ||
    Number(daysText) < 0 ||
    Number(daysText) > 365
  ) {
    showMessage('提前提醒天数必须是0到365')
    return false
  }

  if (!form.remindTime) {
    showMessage('请选择提醒时间')
    return false
  }

  if (form.remark.trim().length > 500) {
    showMessage('备注不能超过500个字符')
    return false
  }

  return true
}

/**
 * 新建或修改提醒。
 */
async function submitReminder() {
  if (
    submitting.value ||
    !validateForm()
  ) {
    return
  }

  submitting.value = true

  try {
    const response = await saveReminder(
      form.status
    )

    fillForm(response.data)

    uni.showToast({
      title: isEditing.value
        ? '修改成功'
        : '提醒创建成功',
      icon: 'success'
    })

    setTimeout(() => {
      goBack()
    }, 600)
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
 * 统一调用创建或修改接口。
 */
async function saveReminder(status) {
  const amountText =
    String(form.amount).trim()

  const data = {
    reminderType: form.reminderType,
    title: form.title.trim(),
    amount: amountText || null,
    nextDueDate: form.nextDueDate,
    remindDaysBefore: Number(
      form.remindDaysBefore
    ),
    remindTime: `${form.remindTime}:00`,
    repeatType: form.repeatType,
    remark:
      form.remark.trim() || null
  }

  if (isEditing.value) {
    data.status = status
  }

  const response = await request({
    url: isEditing.value
      ? `/api/reminders/${reminderId.value}`
      : '/api/reminders',
    method: isEditing.value
      ? 'PUT'
      : 'POST',
    data
  })

  if (
    response.code !== 1 ||
    !response.data
  ) {
    throw new Error(
      response.msg || '提醒保存失败'
    )
  }

  return response
}

/**
 * 二次确认暂停或恢复提醒。
 */
function confirmStatusChange() {
  if (
    statusChanging.value ||
    !validateForm()
  ) {
    return
  }

  const nextStatus =
    form.status === 'ACTIVE'
      ? 'PAUSED'
      : 'ACTIVE'

  const actionText =
    nextStatus === 'PAUSED'
      ? '暂停'
      : '恢复'

  uni.showModal({
    title: `${actionText}提醒`,
    content:
      nextStatus === 'PAUSED'
        ? '暂停后暂时不会生成新的提醒通知，确定暂停吗？'
        : '恢复后会重新按照日期和时间生成通知，确定恢复吗？',
    success: async (result) => {
      if (!result.confirm) {
        return
      }

      statusChanging.value = true

      try {
        const response = await saveReminder(
          nextStatus
        )

        fillForm(response.data)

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
 * 二次确认删除提醒。
 */
function confirmDelete() {
  if (deleting.value) {
    return
  }

  uni.showModal({
    title: '删除提醒',
    content:
      '删除后这条提醒将不再显示，确定删除吗？',
    confirmText: '删除',
    confirmColor: '#c96d5a',
    success: async (result) => {
      if (!result.confirm) {
        return
      }

      await deleteReminder()
    }
  })
}

/**
 * 调用删除提醒接口。
 */
async function deleteReminder() {
  deleting.value = true

  try {
    const response = await request({
      url: `/api/reminders/${reminderId.value}`,
      method: 'DELETE'
    })

    if (response.code !== 1) {
      throw new Error(
        response.msg || '提醒删除失败'
      )
    }

    uni.showToast({
      title: '提醒已删除',
      icon: 'success'
    })

    setTimeout(() => {
      goBack()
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
 * 返回提醒列表。
 */
function goBack() {
  uni.navigateBack({
    delta: 1,
    fail: () => {
      uni.redirectTo({
        url: '/pages/reminders/index'
      })
    }
  })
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
 * 显示操作提示。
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

.form-card {
  padding: 8rpx 28rpx;
  border: 1px solid #e4ece1;
  border-radius: 24rpx;
  background: #ffffff;
}

.form-item {
  padding: 27rpx 0;
  border-bottom: 1px solid #edf2eb;
}

.last-item {
  border-bottom: none;
}

.form-label {
  display: block;
  margin-bottom: 16rpx;
  color: #506957;
  font-size: 25rpx;
  font-weight: 600;
}

.label-row {
  display: flex;
  justify-content: space-between;
}

.optional-label {
  color: #a0aaa2;
  font-size: 21rpx;
}

.type-tabs {
  display: flex;
  gap: 12rpx;
}

.type-tab {
  display: flex;
  min-width: 0;
  flex: 1;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  padding: 20rpx 10rpx;
  border: 1px solid #e2eae0;
  border-radius: 16rpx;
  background: #f7faf5;
  color: #76857a;
  font-size: 23rpx;
}

.type-tab.active {
  border-color: #a8cca5;
  background: #e8f4e3;
  color: #417553;
  font-weight: 600;
}

.expense-tab.active {
  border-color: #e3b998;
  background: #fff1e5;
  color: #ad704e;
}

.type-icon {
  font-size: 28rpx;
  font-weight: 700;
}

.form-input,
.money-input,
.days-input,
.picker-value {
  box-sizing: border-box;
  min-height: 82rpx;
  border-radius: 15rpx;
  background: #f7faf5;
}

.form-input {
  width: 100%;
  padding: 0 22rpx;
  color: #374b3d;
  font-size: 26rpx;
}

.money-input,
.days-input,
.picker-value {
  display: flex;
  align-items: center;
}

.money-input,
.days-input {
  padding: 0 22rpx;
}

.money-symbol {
  margin-right: 12rpx;
  color: #417553;
  font-size: 31rpx;
  font-weight: 700;
}

.money-value,
.days-value {
  min-width: 0;
  flex: 1;
  color: #374b3d;
  font-size: 28rpx;
}

.days-unit {
  color: #7c8a7f;
  font-size: 24rpx;
}

.picker-value {
  justify-content: space-between;
  padding: 0 22rpx;
  color: #526458;
  font-size: 25rpx;
}

.picker-arrow {
  color: #94a298;
  font-size: 38rpx;
}

.form-tip {
  display: block;
  margin-top: 10rpx;
  color: #98a199;
  font-size: 20rpx;
}

.remark-input {
  width: 100%;
  height: 180rpx;
  box-sizing: border-box;
  padding: 20rpx 22rpx;
  border-radius: 15rpx;
  background: #f7faf5;
  color: #374b3d;
  font-size: 24rpx;
  line-height: 1.6;
}

.word-count {
  display: block;
  margin-top: 9rpx;
  color: #a0aaa2;
  text-align: right;
  font-size: 20rpx;
}

.input-placeholder {
  color: #b0b8b1;
}

.tip-card {
  display: flex;
  gap: 15rpx;
  margin-top: 22rpx;
  padding: 22rpx;
  border-radius: 18rpx;
  background: #edf6e9;
}

.tip-icon {
  flex-shrink: 0;
  font-size: 29rpx;
}

.tip-text {
  color: #718075;
  font-size: 21rpx;
  line-height: 1.6;
}

.save-button {
  margin-top: 30rpx;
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

.save-button[disabled] {
  background: #b7cbb9;
  color: #ffffff;
}
.management-card,
.danger-card {
  margin-top: 24rpx;
  padding: 28rpx;
  border: 1px solid #e4ece1;
  border-radius: 22rpx;
  background: #ffffff;
}

.management-title,
.danger-title {
  display: block;
  font-size: 26rpx;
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
  font-size: 21rpx;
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
</style>
