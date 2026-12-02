<template>
  <view class="page">
    <view class="heading">
      <view class="heading-copy">
        <text class="title">预算管理</text>
        <text class="page-description">规划本月可用金额</text>
      </view>

      <picker
        mode="date"
        fields="month"
        :value="month"
        @change="onMonthChange"
      >
        <view class="month-picker">
          <view class="calendar-icon"></view>
          <text>
            {{ formatMonthLabel(month) }}
          </text>
        </view>
      </picker>
    </view>

    <view v-if="loading" class="state">
      正在加载预算...
    </view>

    <view
      v-else-if="errorText"
      class="state"
    >
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadBudget"
      >
        重试
      </button>
    </view>

    <template v-else>
      <view class="summary-card">
        <text class="summary-label">
          本月总预算
        </text>

        <text class="total-amount">
          ¥{{ formatMoney(budget.totalBudgetAmount) }}
        </text>

        <view class="usage-info">
          <text>
            已支出
            ¥{{ formatMoney(budget.totalUsedAmount) }}
          </text>

          <text>
            剩余
            ¥{{ formatMoney(budget.totalRemainingAmount) }}
          </text>
        </view>

        <view class="bar-track">
          <view
            class="bar-fill"
            :style="{
              width: progressWidth(
                budget.totalUsageRatio
              )
            }"
          ></view>
        </view>

        <text class="usage-ratio">
          已使用
          {{ formatPercent(budget.totalUsageRatio) }}%
        </text>
      </view>

      <view class="section-heading">
        <view>
          <text class="section-title">分类预算</text>
          <text class="section-description">双击分类调整预算</text>
        </view>
        <button class="manage-button" @click="openBudgetEditor()">
          ＋ 设置分类
        </button>
      </view>

      <view
        v-if="configuredCategories.length === 0"
        class="empty-card"
      >
        <text class="empty-title">还没有分类预算</text>
        <text class="empty-description">设置后，这里会显示使用进度和剩余金额</text>
      </view>

      <view
        v-else
        class="category-list"
      >
        <view
          v-for="item in configuredCategories"
          :key="item.categoryId"
          class="category-row"
          @click="handleCategoryDoubleTap(item)"
          @dblclick.stop="openBudgetEditor(item)"
        >
          <view class="category-heading">
            <text class="category-name">
              {{ item.categoryName }}
            </text>

            <text class="category-amount">
              ¥{{ formatMoney(item.usedAmount) }}
              /
              ¥{{ formatMoney(item.budgetAmount) }}
            </text>
          </view>

          <view class="bar-track category-track">
            <view
              class="bar-fill"
              :style="{
                width: progressWidth(
                  item.usageRatio
                )
              }"
            ></view>
          </view>

          <view class="category-footer">
            <text class="remaining">
              剩余 ¥{{ formatMoney(item.remainingAmount) }}
            </text>
          </view>

        </view>
      </view>
    </template>

    <view
      v-if="editorVisible"
      class="editor-mask"
      @click="closeBudgetEditor"
    >
      <view class="editor-sheet" @click.stop>
        <view class="editor-header">
          <view>
            <text class="editor-title">设置分类预算</text>
            <text class="editor-description">选择分类，再填写这个月可花的金额</text>
          </view>
          <text class="editor-close" @click="closeBudgetEditor">×</text>
        </view>

        <picker
          mode="selector"
          :range="budget.categories"
          range-key="categoryName"
          :value="editorCategoryIndex"
          @change="onEditorCategoryChange"
        >
          <view class="editor-field">
            <text class="field-label">分类</text>
            <view class="field-value">
              <text>{{ selectedEditorCategory?.categoryName || '请选择' }}</text>
              <text class="picker-action">{{ selectedEditorCategory ? '更换' : '选择' }}</text>
            </view>
          </view>
        </picker>

        <view class="editor-field amount-field">
          <text class="field-label">预算金额</text>
          <view class="amount-input-wrap">
            <text>¥</text>
            <input
              v-if="selectedEditorCategory"
              v-model="draftAmounts[selectedEditorCategory.categoryId]"
              class="budget-input"
              type="digit"
              placeholder="0.00"
            />
          </view>
        </view>

        <view class="editor-actions">
          <button
            v-if="selectedEditorCategory && Number(selectedEditorCategory.budgetAmount) > 0"
            class="clear-button"
            :disabled="savingCategoryId !== null"
            @click="confirmClearBudget(selectedEditorCategory)"
          >
            清除预算
          </button>
          <button
            class="save-button"
            :disabled="!selectedEditorCategory || savingCategoryId !== null"
            @click="saveCategoryBudget(selectedEditorCategory)"
          >
            {{ savingCategoryId !== null ? '保存中...' : '保存预算' }}
          </button>
        </view>
      </view>
    </view>

    <BottomNav active-page="budget" />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'
import BottomNav from '../../components/BottomNav.vue'

/**
 * 获取当前月份，格式为YYYY-MM。
 */
function getCurrentMonth() {
  const now = new Date()

  const monthNumber = String(
    now.getMonth() + 1
  ).padStart(2, '0')

  return `${now.getFullYear()}-${monthNumber}`
}

const month = ref(getCurrentMonth())
const loading = ref(false)
const errorText = ref('')
const savingCategoryId = ref(null)
const draftAmounts = ref({})
const editorVisible = ref(false)
const editorCategoryIndex = ref(0)
let lastCategoryTapId = null
let lastCategoryTapAt = 0

const budget = ref({
  totalBudgetAmount: '0.00',
  totalUsedAmount: '0.00',
  totalRemainingAmount: '0.00',
  totalUsageRatio: '0',
  categories: []
})

const configuredCategories = computed(() =>
  budget.value.categories.filter(
    (item) => Number(item.budgetAmount) > 0
  )
)

const selectedEditorCategory = computed(() =>
  budget.value.categories[editorCategoryIndex.value] || null
)

/**
 * 同时兼容电脑双击和手机双击。
 * 第一次点击只做提示，700毫秒内再次点击同一分类才打开编辑面板。
 */
function handleCategoryDoubleTap(category) {
  const now = Date.now()
  const isSecondTap =
    Number(lastCategoryTapId) === Number(category.categoryId) &&
    now - lastCategoryTapAt <= 700

  if (isSecondTap) {
    lastCategoryTapId = null
    lastCategoryTapAt = 0
    openBudgetEditor(category)
    return
  }

  lastCategoryTapId = category.categoryId
  lastCategoryTapAt = now

  uni.showToast({
    title: '再次点击可调整预算',
    icon: 'none',
    duration: 800
  })
}

function openBudgetEditor(category = null) {
  if (editorVisible.value) {
    return
  }

  if (budget.value.categories.length === 0) {
    uni.showToast({
      title: '当前没有可设置的支出分类',
      icon: 'none'
    })
    return
  }

  if (category) {
    const matchedIndex = budget.value.categories.findIndex(
      (item) =>
        Number(item.categoryId) ===
        Number(category.categoryId)
    )

    editorCategoryIndex.value =
      matchedIndex >= 0 ? matchedIndex : 0
  } else {
    editorCategoryIndex.value = 0
  }

  editorVisible.value = true
}

function closeBudgetEditor() {
  if (savingCategoryId.value !== null) {
    return
  }

  editorVisible.value = false
}

function onEditorCategoryChange(event) {
  editorCategoryIndex.value = Number(event.detail.value)
}

/**
 * 查询指定月份的预算信息。
 */
async function loadBudget() {
  loading.value = true
  errorText.value = ''

  try {
    const response = await request({
      url: `/api/budgets/monthly/${month.value}`,
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '预算加载失败'
      )
    }

    budget.value = {
      ...response.data,
      categories: Array.isArray(
        response.data.categories
      )
        ? response.data.categories
        : []
    }

    draftAmounts.value =
      Object.fromEntries(
        budget.value.categories.map(
          (item) => [
            item.categoryId,
            Number(item.budgetAmount) > 0
              ? String(item.budgetAmount)
              : ''
          ]
        )
      )
  } catch (error) {
    errorText.value =
      getErrorMessage(
        error,
        '预算加载失败，请检查服务连接'
      )
  } finally {
    loading.value = false
  }
}

/**
 * 保存一项分类预算。
 */
async function saveCategoryBudget(item) {
  const amountText = String(
    draftAmounts.value[item.categoryId] || ''
  ).trim()

  if (
    !/^\d+(\.\d{1,2})?$/.test(amountText) ||
    Number(amountText) <= 0
  ) {
    uni.showToast({
      title: '请输入大于0且最多两位小数的金额',
      icon: 'none'
    })

    return
  }

  savingCategoryId.value = item.categoryId

  try {
    const response = await request({
      url:
        `/api/budgets/monthly/${month.value}` +
        `/categories/${item.categoryId}`,
      method: 'PUT',
      data: {
        amount: Number(amountText).toFixed(2)
      }
    })

    if (
      response.code !== 1 ||
      !response.data
    ) {
      throw new Error(
        response.msg || '预算保存失败'
      )
    }

    budget.value = {
      ...response.data,
      categories: Array.isArray(
        response.data.categories
      )
        ? response.data.categories
        : []
    }

    draftAmounts.value =
      Object.fromEntries(
        budget.value.categories.map(
          (category) => [
            category.categoryId,
            Number(category.budgetAmount) > 0
              ? String(category.budgetAmount)
              : ''
          ]
        )
      )

    uni.showToast({
      title: '预算已保存',
      icon: 'success'
    })

    editorVisible.value = false
  } catch (error) {
    uni.showToast({
      title: getErrorMessage(
        error,
        '预算保存失败'
      ),
      icon: 'none'
    })
  } finally {
    savingCategoryId.value = null
  }
}

/**
 * 二次确认后清除一项分类预算。
 */
function confirmClearBudget(item) {
  uni.showModal({
    title: '清除分类预算',
    content:
      `确定清除“${item.categoryName}”` +
      '的预算设置吗？账单不会删除。',
    confirmText: '清除',
    success: async (result) => {
      if (
        !result.confirm ||
        savingCategoryId.value !== null
      ) {
        return
      }

      savingCategoryId.value =
        item.categoryId

      try {
        const response = await request({
          url:
            `/api/budgets/monthly/${month.value}` +
            `/categories/${item.categoryId}`,
          method: 'DELETE'
        })

        if (response.code !== 1) {
          throw new Error(
            response.msg || '清除预算失败'
          )
        }

        await loadBudget()

        editorVisible.value = false

        uni.showToast({
          title: '预算已清除',
          icon: 'success'
        })
      } catch (error) {
        uni.showToast({
          title: getErrorMessage(
            error,
            '清除预算失败'
          ),
          icon: 'none'
        })
      } finally {
        savingCategoryId.value = null
      }
    }
  })
}

/**
 * 切换预算月份。
 */
function onMonthChange(event) {
  month.value = event.detail.value
  loadBudget()
}

/**
 * 将金额格式化为两位小数。
 */
function formatMoney(value) {
  const numberValue = Number(value || 0)

  return Number.isFinite(numberValue)
    ? numberValue.toFixed(2)
    : '0.00'
}

/**
 * 将比例转换成整数百分比。
 */
function formatPercent(ratio) {
  const percent =
    Number(ratio || 0) * 100

  return Math.round(
    Math.max(0, percent)
  )
}

/**
 * 生成进度条宽度。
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
 * 将YYYY-MM转换成中文月份。
 */
function formatMonthLabel(value) {
  if (!value || !value.includes('-')) {
    return value
  }

  const [year, monthNumber] =
    value.split('-')

  return `${year}年${Number(monthNumber)}月`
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
  loadBudget()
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

.heading,
.category-heading,
.usage-info {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.heading {
  gap: 24rpx;
  margin-bottom: 28rpx;
}

.title,
.section-title {
  color: #315c42;
  font-weight: 700;
}

.title {
  font-size: 38rpx;
}

.section-title {
  display: block;
  margin-bottom: 20rpx;
  font-size: 30rpx;
}

.month-picker {
  display: flex;
  align-items: center;
  gap: 10rpx;
  color: #315c42;
  font-size: 25rpx;
}

.month-arrow,
.remaining {
  color: #8a968d;
  font-size: 22rpx;
}

.summary-card {
  margin-bottom: 36rpx;
  padding: 32rpx;
  border-radius: 22rpx;
  background: #4f8d61;
  color: #ffffff;
}

.summary-label {
  color: rgba(255, 255, 255, 0.78);
  font-size: 24rpx;
}

.total-amount {
  display: block;
  margin-top: 8rpx;
  font-size: 48rpx;
  font-weight: 700;
}

.usage-info {
  gap: 12rpx;
  margin-top: 28rpx;
  color: rgba(255, 255, 255, 0.85);
  font-size: 22rpx;
}

.bar-track {
  height: 12rpx;
  margin-top: 18rpx;
  overflow: hidden;
  border-radius: 6rpx;
  background: rgba(255, 255, 255, 0.25);
}

.bar-fill {
  height: 100%;
  border-radius: 6rpx;
  background: #ffe29c;
}

.usage-ratio {
  display: block;
  margin-top: 10rpx;
  color: rgba(255, 255, 255, 0.8);
  text-align: right;
  font-size: 22rpx;
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.category-row {
  padding: 24rpx;
  border: 1px solid #e7efe5;
  border-radius: 18rpx;
  background: #ffffff;
}

.category-name {
  color: #315c42;
  font-size: 28rpx;
  font-weight: 600;
}

.category-amount {
  color: #526258;
  font-size: 23rpx;
}

.category-track {
  background: #eef5ec;
}

.category-track .bar-fill {
  background: #a9d4ad;
}

.remaining {
  display: block;
  margin-top: 10rpx;
  text-align: right;
}

.budget-editor {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-top: 20rpx;
}

.budget-input {
  min-width: 0;
  height: 68rpx;
  flex: 1;
  box-sizing: border-box;
  padding: 0 16rpx;
  border: 1px solid #d7e3d8;
  border-radius: 10rpx;
  background: #ffffff;
  color: #315c42;
  font-size: 24rpx;
}

.save-button,
.clear-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 20rpx;
  border-radius: 10rpx;
  font-size: 23rpx;
  line-height: 68rpx;
}

.save-button {
  background: #4f8d61;
  color: #ffffff;
}

.clear-button {
  border: 1px solid #ead3d0;
  background: #ffffff;
  color: #c94f45;
}

.state,
.empty-card {
  padding: 64rpx 20rpx;
  color: #8a968d;
  text-align: center;
  font-size: 25rpx;
}

.empty-card {
  border: 1px dashed #dce7da;
  border-radius: 18rpx;
  background: #ffffff;
}

.retry-button {
  margin: 24rpx auto 0;
  border: 1px solid #d7e3d8;
  border-radius: 10rpx;
  background: #ffffff;
  color: #417553;
  font-size: 24rpx;
}

.save-button::after,
.clear-button::after,
.retry-button::after {
  border: none;
}

/* 预算页：页面负责查看，分类选择与金额修改集中到底部面板。 */
.heading {
  align-items: flex-end;
}

.heading-copy {
  position: relative;
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  padding-left: 18rpx;
}

.heading-copy::before {
  position: absolute;
  top: 5rpx;
  bottom: 5rpx;
  left: 0;
  width: 5rpx;
  border-radius: 4rpx;
  background: #82a96f;
  content: '';
}

.title {
  color: #303b34;
  font-size: 33rpx;
  font-weight: 630;
  letter-spacing: 0;
}

.page-description {
  margin-top: 5rpx;
  color: #929b95;
  font-size: 20rpx;
}

.month-picker {
  padding: 10rpx 15rpx;
  border: 1px solid #e0e5e0;
  border-radius: 14rpx;
  background: #ffffff;
  color: #65736a;
  font-size: 22rpx;
}

.calendar-icon {
  position: relative;
  width: 24rpx;
  height: 22rpx;
  border: 2rpx solid #829087;
  border-radius: 5rpx;
}

.calendar-icon::before {
  position: absolute;
  top: 4rpx;
  right: 0;
  left: 0;
  height: 2rpx;
  background: #829087;
  content: '';
}

.summary-card {
  border: 1px solid #dfe6df;
  background: #f1f7ed;
  color: #334038;
}

.summary-label,
.usage-info,
.usage-ratio {
  color: #748079;
}

.total-amount {
  color: #334038;
}

.summary-card .bar-track {
  background: #dce5dd;
}

.summary-card .bar-fill {
  background: #82a96f;
}

.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  margin-bottom: 18rpx;
}

.section-heading > view {
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.section-title {
  margin-bottom: 0;
  color: #354039;
  font-size: 28rpx;
  font-weight: 620;
}

.section-description {
  color: #929a95;
  font-size: 19rpx;
}

.manage-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 18rpx;
  border: 1px solid #dce3dc;
  border-radius: 14rpx;
  background: #ffffff;
  color: #596c60;
  font-size: 21rpx;
  line-height: 58rpx;
}

.manage-button::after {
  border: none;
}

.empty-card {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.empty-title {
  color: #5e6b63;
  font-size: 25rpx;
  font-weight: 600;
}

.empty-description {
  color: #9aa29d;
  font-size: 20rpx;
}

.category-list {
  gap: 12rpx;
}

.category-row {
  padding: 22rpx;
  border-color: #e3e8e3;
  border-radius: 16rpx;
  cursor: pointer;
  transition: background-color 0.16s ease;
}

.category-row:active {
  background: #f1f7ed !important;
}

.category-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10rpx;
}

.category-footer .remaining {
  margin: 0;
  text-align: left;
}

@media (hover: hover) {
  .category-row:hover {
    background: #f8fbf6 !important;
  }
}

.editor-mask {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 300;
  display: flex;
  align-items: flex-end;
  background: rgba(38, 48, 42, 0.34);
}

.editor-sheet {
  width: 100%;
  max-width: 720px;
  margin: 0 auto;
  padding: 30rpx 28rpx calc(30rpx + env(safe-area-inset-bottom));
  border-radius: 28rpx 28rpx 0 0;
  background: #f8faf8;
}

.editor-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 26rpx;
}

.editor-title,
.editor-description {
  display: block;
}

.editor-title {
  color: #344038;
  font-size: 31rpx;
  font-weight: 650;
}

.editor-description {
  margin-top: 6rpx;
  color: #8e9791;
  font-size: 20rpx;
}

.editor-close {
  padding: 0 8rpx;
  color: #8e9791;
  font-size: 45rpx;
  line-height: 1;
}

.editor-field {
  display: flex;
  min-height: 82rpx;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  padding: 0 20rpx;
  border: 1px solid #e1e6e1;
  border-radius: 16rpx;
  background: #ffffff;
}

.amount-field {
  margin-top: 14rpx;
}

.field-label {
  flex-shrink: 0;
  color: #7b857e;
  font-size: 22rpx;
}

.field-value,
.amount-input-wrap {
  display: flex;
  min-width: 0;
  flex: 1;
  align-items: center;
  justify-content: flex-end;
  gap: 9rpx;
  color: #4d5c52;
  font-size: 24rpx;
}

.picker-action {
  flex-shrink: 0;
  padding: 8rpx 13rpx;
  border-radius: 11rpx;
  background: #f1f7ed;
  color: #607166;
  font-size: 20rpx;
}

.amount-input-wrap .budget-input {
  height: 78rpx;
  padding: 0;
  border: 0;
  text-align: right;
  font-size: 27rpx;
}

.editor-actions {
  display: flex;
  gap: 12rpx;
  margin-top: 24rpx;
}

.editor-actions button {
  margin: 0;
  flex: 1;
  line-height: 76rpx;
}

.editor-actions .save-button {
  background: #a9c98f;
  color: #2e4229;
}

@media (max-width: 380px) {
  .heading {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
