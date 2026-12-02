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
          {{ pageTitle }}
        </text>

        <text class="page-subtitle">
          {{ pageSubtitle }}
        </text>
      </view>
    </view>

    <view
      v-if="loading"
      class="state-card"
    >
      正在加载记录信息...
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
      <view class="goal-summary">
        <view>
          <text class="summary-label">
            当前目标
          </text>

          <text class="goal-name">
            {{ goal.name }}
          </text>
        </view>

        <view class="balance-area">
          <text class="summary-label">
            当前已存
          </text>

          <text class="saved-amount">
            ¥{{ formatMoney(goal.savedAmount) }}
          </text>
        </view>
      </view>

      <view class="form-card">
        <view
          v-if="isEditing"
          class="form-item"
        >
          <text class="form-label">
            记录类型
          </text>

          <view class="type-tabs">
            <view
              :class="[
                'type-tab',
                {
                  active:
                    recordType === 'DEPOSIT'
                }
              ]"
              @click="selectRecordType('DEPOSIT')"
            >
              存入
            </view>

            <view
              :class="[
                'type-tab',
                'withdrawal-tab',
                {
                  active:
                    recordType === 'WITHDRAWAL'
                }
              ]"
              @click="selectRecordType('WITHDRAWAL')"
            >
              取出
            </view>
          </view>
        </view>

        <view class="form-item">
          <text class="form-label">
            {{
              recordType === 'DEPOSIT'
                ? '存入金额'
                : '取出金额'
            }}
          </text>

          <view
            :class="[
              'money-input',
              {
                'withdrawal-money':
                  recordType === 'WITHDRAWAL'
              }
            ]"
          >
            <text class="money-symbol">
              ¥
            </text>

            <input
              v-model="form.amount"
              class="money-value"
              type="digit"
              maxlength="13"
              placeholder="0.00"
              placeholder-class="input-placeholder"
            />
          </view>

          <text
            v-if="recordType === 'WITHDRAWAL'"
            class="balance-tip"
          >
            本次最多可取出
            ¥{{ formatMoney(availableWithdrawal) }}
          </text>
        </view>

        <view class="form-item">
          <text class="form-label">
            操作日期
          </text>

          <picker
            mode="date"
            :value="form.recordDate"
            :start="goal.startDate"
            :end="today"
            @change="changeRecordDate"
          >
            <view class="date-picker">
              <text>{{ form.recordDate }}</text>
              <text class="picker-arrow">›</text>
            </view>
          </picker>
        </view>

        <view class="form-item last-item">
          <view class="label-row">
            <text class="form-label">
              备注
            </text>

            <text class="optional-text">
              选填
            </text>
          </view>

          <textarea
            v-model="form.remark"
            class="remark-input"
            maxlength="300"
            :placeholder="
              recordType === 'DEPOSIT'
                ? '例如：本周存入'
                : '例如：临时使用'
            "
            placeholder-class="input-placeholder"
          />

          <text class="word-count">
            {{ form.remark.length }}/300
          </text>
        </view>
      </view>

      <view
        v-if="
          !isEditing &&
          goal.startDate > today
        "
        class="warning-card"
      >
        这个目标将在 {{ goal.startDate }} 开始，开始前不能添加记录。
      </view>

      <button
        :class="[
          'submit-button',
          {
            'withdrawal-submit':
              recordType === 'WITHDRAWAL'
          }
        ]"
        :disabled="
          submitting ||
          (
            !isEditing &&
            goal.startDate > today
          )
        "
        @click="submitRecord"
      >
        {{
          submitting
            ? '正在保存...'
            : submitText
        }}
      </button>

      <view
        v-if="isEditing"
        class="danger-card"
      >
        <text class="danger-title">
          删除记录
        </text>

        <text class="danger-description">
          删除后目标金额和进度会重新计算。若删除后余额小于零，后端会拒绝删除。
        </text>

        <button
          class="delete-button"
          :disabled="deleting"
          @click="confirmDelete"
        >
          {{
            deleting
              ? '正在删除...'
              : '删除这条记录'
          }}
        </button>
      </view>
    </template>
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

const goalId = ref(null)
const recordId = ref(null)
const recordType = ref('DEPOSIT')
const isEditing = ref(false)

const originalRecordType = ref('')
const originalAmount = ref(0)

const goal = ref(null)
const loading = ref(false)
const submitting = ref(false)
const deleting = ref(false)
const errorText = ref('')

const today = formatDate(new Date())

const form = reactive({
  amount: '',
  recordDate: today,
  remark: ''
})

const pageTitle = computed(() => {
  if (isEditing.value) {
    return '编辑存钱记录'
  }

  return recordType.value === 'DEPOSIT'
    ? '存入一笔'
    : '取出一笔'
})

const pageSubtitle = computed(() => {
  if (isEditing.value) {
    return '修正这一次资金变化'
  }

  return recordType.value === 'DEPOSIT'
    ? '离目标再近一点'
    : '记录目标资金的临时使用'
})

const submitText = computed(() => {
  if (isEditing.value) {
    return '保存修改'
  }

  return recordType.value === 'DEPOSIT'
    ? '确认存入'
    : '确认取出'
})

/**
 * 可取出金额。
 *
 * 编辑时要先撤销原记录对余额的影响，
 * 再判断修改后的取出金额是否合理。
 */
const availableWithdrawal = computed(() => {
  const currentSaved =
    Number(goal.value?.savedAmount || 0)

  if (!isEditing.value) {
    return Math.max(0, currentSaved)
  }

  const originalSignedAmount =
    originalRecordType.value === 'DEPOSIT'
      ? originalAmount.value
      : -originalAmount.value

  return Math.max(
    0,
    currentSaved - originalSignedAmount
  )
})

/**
 * 接收新增或编辑模式需要的参数。
 */
onLoad((options) => {
  const parsedGoalId = Number(options.goalId)

  if (
    !Number.isInteger(parsedGoalId) ||
    parsedGoalId <= 0
  ) {
    errorText.value = '目标参数不正确'
    return
  }

  goalId.value = parsedGoalId
  isEditing.value = options.mode === 'edit'

  if (isEditing.value) {
    prepareEditMode(options)
  } else {
    prepareCreateMode(options)
  }

  if (!errorText.value) {
    loadGoal()
  }
})

/**
 * 准备新增模式。
 */
function prepareCreateMode(options) {
  if (
    options.type !== 'DEPOSIT' &&
    options.type !== 'WITHDRAWAL'
  ) {
    errorText.value = '存钱记录类型不正确'
    return
  }

  recordType.value = options.type
}

/**
 * 从详情页暂存的数据中准备编辑模式。
 */
function prepareEditMode(options) {
  const parsedRecordId = Number(options.recordId)
  const storedRecord = uni.getStorageSync(
    'editingSavingsRecord'
  )

  uni.removeStorageSync(
    'editingSavingsRecord'
  )

  if (
    !Number.isInteger(parsedRecordId) ||
    parsedRecordId <= 0 ||
    !storedRecord ||
    Number(storedRecord.id) !== parsedRecordId ||
    Number(storedRecord.goalId) !== goalId.value
  ) {
    errorText.value = '存钱记录参数不正确，请返回后重试'
    return
  }

  recordId.value = parsedRecordId
  recordType.value = storedRecord.recordType
  originalRecordType.value =
    storedRecord.recordType
  originalAmount.value =
    Number(storedRecord.amount || 0)

  form.amount = String(
    storedRecord.amount || ''
  )
  form.recordDate =
    storedRecord.recordDate || today
  form.remark =
    storedRecord.remark || ''
}

/**
 * 查询目标状态和当前余额。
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

    if (
      !isEditing.value &&
      goal.value.status !== 'ACTIVE'
    ) {
      throw new Error(
        '只有进行中的目标才能新增存钱记录'
      )
    }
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
 * 编辑时切换存入或取出类型。
 */
function selectRecordType(type) {
  recordType.value = type
}

/**
 * 修改记录日期。
 */
function changeRecordDate(event) {
  form.recordDate = event.detail.value
}

/**
 * 校验记录表单。
 */
function validateForm() {
  const amountText =
    String(form.amount).trim()

  const amountPattern =
    /^(0|[1-9][0-9]{0,9})(\.[0-9]{1,2})?$/

  if (
    !amountPattern.test(amountText) ||
    Number(amountText) <= 0
  ) {
    showMessage('请输入正确的金额')
    return false
  }

  if (
    recordType.value === 'WITHDRAWAL' &&
    Number(amountText) >
      availableWithdrawal.value
  ) {
    showMessage('取出金额不能超过可用金额')
    return false
  }

  if (!form.recordDate) {
    showMessage('请选择操作日期')
    return false
  }

  if (form.recordDate < goal.value.startDate) {
    showMessage('操作日期不能早于目标开始日期')
    return false
  }

  if (form.recordDate > today) {
    showMessage('操作日期不能晚于今天')
    return false
  }

  if (form.remark.trim().length > 300) {
    showMessage('备注不能超过300个字符')
    return false
  }

  return true
}

/**
 * 新增或修改存钱记录。
 */
async function submitRecord() {
  if (
    submitting.value ||
    !validateForm()
  ) {
    return
  }

  submitting.value = true

  try {
    const url = isEditing.value
      ? `/api/savings/goals/${goalId.value}` +
        `/records/${recordId.value}`
      : `/api/savings/goals/${goalId.value}/records`

    const response = await request({
      url,
      method: isEditing.value
        ? 'PUT'
        : 'POST',
      data: {
        recordType: recordType.value,
        amount: String(form.amount).trim(),
        recordDate: form.recordDate,
        remark:
          form.remark.trim() || null
      }
    })

    if (
      response.code !== 1 ||
      !response.data ||
      !response.data.record
    ) {
      throw new Error(
        response.msg || '存钱记录保存失败'
      )
    }

    uni.showToast({
      title: isEditing.value
        ? '修改成功'
        : recordType.value === 'DEPOSIT'
          ? '存入成功'
          : '取出成功',
      icon: 'success'
    })

    setTimeout(() => {
      goBack()
    }, 600)
  } catch (error) {
    showMessage(
      getErrorMessage(
        error,
        '操作失败，请稍后重试'
      )
    )
  } finally {
    submitting.value = false
  }
}

/**
 * 二次确认删除存钱记录。
 */
function confirmDelete() {
  if (deleting.value) {
    return
  }

  uni.showModal({
    title: '删除记录',
    content:
      '删除后目标余额和进度会重新计算，确定删除吗？',
    confirmText: '删除',
    confirmColor: '#c96d5a',
    success: async (result) => {
      if (!result.confirm) {
        return
      }

      await deleteRecord()
    }
  })
}

/**
 * 调用删除存钱记录接口。
 */
async function deleteRecord() {
  deleting.value = true

  try {
    const response = await request({
      url:
        `/api/savings/goals/${goalId.value}` +
        `/records/${recordId.value}`,
      method: 'DELETE'
    })

    if (response.code !== 1) {
      throw new Error(
        response.msg || '存钱记录删除失败'
      )
    }

    uni.showToast({
      title: '记录已删除',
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
 * 金额统一显示两位小数。
 */
function formatMoney(value) {
  const numberValue = Number(value || 0)

  return Number.isFinite(numberValue)
    ? numberValue.toFixed(2)
    : '0.00'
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

.goal-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 26rpx;
  border: 1px solid #e4ece1;
  border-radius: 22rpx;
  background: #ffffff;
}

.summary-label,
.goal-name,
.saved-amount {
  display: block;
}

.summary-label {
  color: #98a199;
  font-size: 21rpx;
}

.goal-name {
  max-width: 370rpx;
  margin-top: 7rpx;
  overflow: hidden;
  color: #506957;
  font-size: 28rpx;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.balance-area {
  text-align: right;
}

.saved-amount {
  margin-top: 7rpx;
  color: #417553;
  font-size: 28rpx;
  font-weight: 700;
}

.form-card {
  margin-top: 22rpx;
  padding: 8rpx 28rpx;
  border: 1px solid #e4ece1;
  border-radius: 24rpx;
  background: #ffffff;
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

.type-tabs {
  display: flex;
  gap: 10rpx;
  padding: 8rpx;
  border-radius: 16rpx;
  background: #edf3eb;
}

.type-tab {
  flex: 1;
  padding: 17rpx;
  border-radius: 12rpx;
  color: #7d8d80;
  text-align: center;
  font-size: 24rpx;
}

.type-tab.active {
  background: #ffffff;
  color: #417553;
  font-weight: 600;
}

.withdrawal-tab.active {
  color: #ae6d4d;
}

.money-input,
.date-picker {
  box-sizing: border-box;
  min-height: 88rpx;
  border-radius: 16rpx;
  background: #f3f8f0;
}

.money-input {
  display: flex;
  align-items: center;
  padding: 0 22rpx;
}

.withdrawal-money {
  background: #fff6ef;
}

.money-symbol {
  margin-right: 12rpx;
  color: #417553;
  font-size: 34rpx;
  font-weight: 700;
}

.withdrawal-money .money-symbol {
  color: #ae6d4d;
}

.money-value {
  min-width: 0;
  flex: 1;
  color: #374b3d;
  font-size: 34rpx;
  font-weight: 700;
}

.balance-tip {
  display: block;
  margin-top: 12rpx;
  color: #9a8171;
  font-size: 21rpx;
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

.warning-card {
  margin-top: 22rpx;
  padding: 22rpx;
  border-radius: 17rpx;
  background: #fff2df;
  color: #a17333;
  font-size: 22rpx;
  line-height: 1.6;
}

.submit-button {
  margin-top: 32rpx;
  border: none;
  border-radius: 18rpx;
  background: #76a87e;
  color: #ffffff;
  font-size: 27rpx;
  font-weight: 600;
  line-height: 92rpx;
}

.withdrawal-submit {
  background: #d48d68;
}

.submit-button::after {
  border: none;
}

.submit-button[disabled] {
  background: #b9c8ba;
  color: #ffffff;
}

.danger-card {
  margin-top: 24rpx;
  padding: 28rpx;
  border: 1px solid #f0ddd8;
  border-radius: 22rpx;
  background: #fffdfc;
}

.danger-title {
  display: block;
  color: #ad604f;
  font-size: 26rpx;
  font-weight: 700;
}

.danger-description {
  display: block;
  margin-top: 10rpx;
  color: #91827f;
  font-size: 21rpx;
  line-height: 1.6;
}

.delete-button {
  width: 100%;
  margin-top: 22rpx;
  border: 1px solid #efd4ce;
  border-radius: 16rpx;
  background: #ffffff;
  color: #bd6654;
  font-size: 24rpx;
  line-height: 76rpx;
}

.delete-button::after {
  border: none;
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
