<template>
  <view class="page">
	  <view class="brand-header">
	    <view class="brand-icon">🌱</view>

	    <view class="brand-copy">
	      <text class="brand-name">小芽记账</text>
	      <text class="brand-caption">
	        让每一笔都有生长的方向
	      </text>
	    </view>

	    <view class="header-shortcuts">
	      <view
	        class="shortcut-entry"
	        @click="openReminderPage"
	      >
	        <text class="shortcut-icon">⏰</text>
	        <text class="shortcut-label">提醒</text>
	      </view>

	      <view
	        class="shortcut-entry notification-entry"
	        @click="openNotificationPage"
	      >
	        <text class="shortcut-icon">🔔</text>
	        <text class="shortcut-label">消息</text>

	        <text
	          v-if="unreadNotificationCount > 0"
	          class="unread-badge"
	        >
	          {{
	            unreadNotificationCount > 99
	              ? '99+'
	              : unreadNotificationCount
	          }}
	        </text>
	      </view>
	    </view>
	  </view>
    <view class="heading">
      <view class="heading-copy">
        <text class="title">账单</text>
        <text class="page-description">本月收支明细</text>
        <picker
          mode="date"
          fields="month"
          :value="month"
          @change="onMonthChange"
        >
          <view class="month-picker">
            <view class="calendar-icon"></view>
            <text class="month-label">{{ month.replace('-', '年') }}月</text>
          </view>
        </picker>
      </view>
      <view class="actions">
        <button
          class="ai-bill-button"
          @click="openAiBillPage"
        >
          智能记账
        </button>
        <button class="add-button" @click="goToCreate">
          ＋ 记一笔
        </button>
      </view>
    </view>
	<view class="summary-card">
	  <view class="summary-heading">
	    <text>本月收支</text>
	    <view class="summary-meta">
	      <text>共 {{ monthlyStats.billCount }} 笔</text>
	      <text
	        class="refresh-link"
	        @click="refreshHome"
	      >
	        刷新
	      </text>
	    </view>
	  </view>

	  <view class="summary-totals">
	    <view>
	      <text class="summary-label">总支出</text>
	      <text class="summary-amount">
	        ¥{{ Number(monthlyStats.totalExpense).toFixed(2) }}
	      </text>
	    </view>

	    <view class="summary-income">
	      <text class="summary-label">总收入</text>
	      <text class="summary-amount">
	        ¥{{ Number(monthlyStats.totalIncome).toFixed(2) }}
	      </text>
	    </view>
	  </view>
	</view>
<view class="budget-summary">
  <view class="budget-summary-heading">
    <text>本月预算</text>
    <text>已使用 {{ Math.round(Number(monthlyBudget.totalUsageRatio) * 100) }}%</text>
  </view>

  <view class="budget-summary-amounts">
    <text>已支出 ¥{{ Number(monthlyBudget.totalUsedAmount).toFixed(2) }}</text>
    <text>剩余 ¥{{ Number(monthlyBudget.totalRemainingAmount).toFixed(2) }}</text>
  </view>

  <view class="budget-progress-track">
    <view
      class="budget-progress-fill"
      :style="{ width: budgetProgressWidth(monthlyBudget.totalUsageRatio) }"
    ></view>
  </view>

  <text class="budget-total">
    总预算 ¥{{ Number(monthlyBudget.totalBudgetAmount).toFixed(2) }}
  </text>
</view>
    <view class="tabs">
      <button
        :class="['tab', { active: activeType === 'EXPENSE' }]"
        :disabled="loading"
        @click="selectType('EXPENSE')"
      >
        支出
      </button>
      <button
        :class="['tab', { active: activeType === 'INCOME' }]"
        :disabled="loading"
        @click="selectType('INCOME')"
      >
        收入
      </button>
    </view>
	<view class="filter-panel">
	  <view class="search-row">
	    <input
	      v-model="keyword"
	      class="search-input"
	      type="text"
	      maxlength="50"
	      confirm-type="search"
	      placeholder="搜索账单"
	      @confirm="applyFilters"
	    />

	    <view class="search-action" @click="applyFilters">
	      <view class="search-icon"></view>
	      <text>搜索</text>
	    </view>
	    <view
	      :class="['filter-trigger', { active: hasAdvancedFilter }]"
	      @click="filterExpanded = true"
	    >
	      <view class="filter-icon">
	        <view></view>
	        <view></view>
	        <view></view>
	      </view>
	      <text>筛选</text>
	      <text v-if="hasAdvancedFilter" class="filter-badge"></text>
	    </view>
	  </view>

	  <view v-if="hasAdvancedFilter" class="active-filters">
	    <text v-if="dateMode === 'RANGE'" class="filter-chip">
	      {{ startDate }} 至 {{ endDate }}
	    </text>
	    <text v-if="selectedCategoryId" class="filter-chip">
	      {{ categories[categoryIndex]?.name }}
	    </text>
	    <text class="clear-filter-link" @click="clearAdvancedFilters">清除</text>
	  </view>
	</view>

	<view
	  v-if="filterExpanded"
	  class="filter-mask"
	  @click="filterExpanded = false"
	>
	<view class="filter-sheet" @click.stop>
	  <view class="filter-sheet-header">
	    <text class="filter-sheet-title">筛选</text>
	    <text class="filter-close" @click="filterExpanded = false">×</text>
	  </view>
	  <text class="filter-group-label">时间</text>
	  <view class="date-mode-tabs">
	    <view
	      class="date-mode-item"
	      :class="{ active: dateMode === 'MONTH' }"
	      @click="selectDateMode('MONTH')"
	    >
	      本月
	    </view>

	    <view
	      class="date-mode-item"
	      :class="{ active: dateMode === 'RANGE' }"
	      @click="selectDateMode('RANGE')"
	    >
	      自定义日期
	    </view>
	  </view>

	  <view
	    v-if="dateMode === 'RANGE'"
	    class="date-range"
	  >
	    <picker
	      mode="date"
	      :value="startDate"
	      @change="onStartDateChange"
	    >
	      <view class="date-picker">
	        <text class="date-caption">开始</text>
	        <text>{{ startDate || '请选择' }}</text>
	      </view>
	    </picker>

	    <text class="date-separator">
	      至
	    </text>

	    <picker
	      mode="date"
	      :value="endDate"
	      @change="onEndDateChange"
	    >
	      <view class="date-picker">
	        <text class="date-caption">结束</text>
	        <text>{{ endDate || '请选择' }}</text>
	      </view>
	    </picker>
	  </view>

	  <picker
	    mode="selector"
	    :range="categories"
	    range-key="name"
	    :value="categoryIndex"
	    @change="onCategoryChange"
	  >
	    <view class="category-picker filter-field">
	      <view>
	        <text class="filter-field-label">分类</text>
	        <text class="filter-field-value">{{ categories[categoryIndex]?.name || '全部分类' }}</text>
	      </view>
	      <text class="picker-action">{{ selectedCategoryId ? '更换' : '选择' }}</text>
	    </view>
	  </picker>

	  <view class="filter-actions">
	    <button
	      class="reset-filter-button"
	      @click="resetAdvancedFilters"
	    >
	      清除
	    </button>

	    <button
	      class="apply-filter-button"
	      @click="applyFilters"
	    >
	      完成
	    </button>
	  </view>
	</view>
	</view>

    <view v-if="loading" class="state">正在加载账单...</view>

    <view v-else-if="errorText" class="state">
      <text>{{ errorText }}</text>
      <button class="retry-button" @click="loadBills">重试</button>
    </view>

    <view v-else-if="bills.length === 0" class="state">
      暂无符合条件的账单
    </view>

    <view v-else class="bill-section">
      <view class="bill-list-heading">
        <text>{{ activeType === 'EXPENSE' ? '支出明细' : '收入明细' }}</text>
      </view>
      <view class="bill-list">
      <view
        v-for="bill in bills"
        :key="bill.id"
        class="bill-row"
        @click="handleBillDoubleTap(bill)"
        @dblclick.stop="openBillActions(bill)"
      >
        <view class="category-mark">
          {{ String(bill.categoryName || '账').slice(0, 1) }}
        </view>
        <view class="bill-info">
          <view class="bill-main-line">
            <text class="category">{{ bill.categoryName }}</text>
            <text class="date">{{ bill.transactionDate }}</text>
          </view>
          <text class="remark">{{ bill.remark || '无备注' }}</text>
        </view>

        <view class="bill-right">
          <text
            :class="[
              'amount',
              bill.transactionType === 'EXPENSE' ? 'expense' : 'income'
            ]"
          >
            {{ bill.transactionType === 'EXPENSE' ? '-' : '+' }}¥{{ Number(bill.amount).toFixed(2) }}
          </text>
        </view>
      </view>
      </view>
    </view>
	<button
	  v-if="bills.length > 0 && bills.length < totalBills"
	  class="load-more-button"
	  :disabled="loadingMore"
	  @click="loadMoreBills"
	>
	  {{ loadingMore ? '加载中...' : '加载更多' }}
	</button>
	<BottomNav active-page="home" />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'
import BottomNav from '../../components/BottomNav.vue'

function getCurrentMonth() {
  const now = new Date()
  const monthNumber = String(now.getMonth() + 1).padStart(2, '0')
  return `${now.getFullYear()}-${monthNumber}`
}

const month = ref(getCurrentMonth())
/**
 * 当前用户的未读通知数量。
 */
const unreadNotificationCount = ref(0)
// 输入框中的关键词。
const keyword = ref('')

// 高级筛选默认收起，避免首页长期被筛选控件占满。
const filterExpanded = ref(false)
const billActionSheetOpen = ref(false)
let lastBillTapId = null
let lastBillTapAt = 0

// 真正传给后端的关键词。
// 单独保存是为了避免用户每输入一个字就发送一次请求。
const appliedKeyword = ref('')

// MONTH表示按月份查询，RANGE表示按日期范围查询。
const dateMode = ref('MONTH')
const startDate = ref('')
const endDate = ref('')
const activeType = ref('EXPENSE')
const bills = ref([])
const categories = ref([])
const selectedCategoryId = ref('')
const currentPage = ref(1)
const pageSize = 20
const totalBills = ref(0)
const loadingMore = ref(false)
const monthlyStats = ref({
  totalIncome: '0.00',
  totalExpense: '0.00',
  balance: '0.00',
  billCount: 0
})
const monthlyBudget = ref({
  totalBudgetAmount: '0.00',
  totalUsedAmount: '0.00',
  totalRemainingAmount: '0.00',
  totalUsageRatio: '0'
})
const loading = ref(false)
const errorText = ref('')
const categoryIndex = ref(0)

const hasAdvancedFilter = computed(() =>
  dateMode.value === 'RANGE' ||
  Boolean(selectedCategoryId.value)
)

async function loadCategories() {
  try {
    const response = await request({
      url: `/api/categories?type=${activeType.value}`,
      method: 'GET'
    })

    if (response.code !== 1 || !Array.isArray(response.data)) {
      throw new Error(response.msg || '分类加载失败')
    }

    categories.value = [
      { id: '', name: '全部分类' },
      ...response.data
    ]
    categoryIndex.value = 0
    selectedCategoryId.value = ''
  } catch (error) {
    categories.value = [{ id: '', name: '全部分类' }]
    categoryIndex.value = 0
    selectedCategoryId.value = ''

    const message = error && (error.msg || error.message)
    uni.showToast({
      title: message || '分类加载失败',
      icon: 'none'
    })
  }
}
function openAiBillPage() {
  uni.navigateTo({
    url: '/pages/ai-bill/index'
  })
}
function onCategoryChange(event) {
  categoryIndex.value = Number(event.detail.value)

  selectedCategoryId.value = String(
    categories.value[categoryIndex.value]?.id || ''
  )
}
function selectDateMode(mode) {
  dateMode.value = mode

  if (
    mode === 'RANGE' &&
    (!startDate.value || !endDate.value)
  ) {
    startDate.value = getMonthStart(month.value)
    endDate.value = getMonthEnd(month.value)
  }
}

function getMonthStart(monthValue) {
  return `${monthValue}-01`
}

function getMonthEnd(monthValue) {
  const [year, monthNumber] =
    monthValue.split('-').map(Number)

  const lastDay = new Date(
    year,
    monthNumber,
    0
  ).getDate()

  return (
    `${year}-` +
    `${String(monthNumber).padStart(2, '0')}-` +
    `${String(lastDay).padStart(2, '0')}`
  )
}

function onStartDateChange(event) {
  startDate.value = event.detail.value
}

function onEndDateChange(event) {
  endDate.value = event.detail.value
}

function applyFilters() {
  const trimmedKeyword = keyword.value.trim()

  if (trimmedKeyword.length > 50) {
    uni.showToast({
      title: '关键词不能超过50个字符',
      icon: 'none'
    })
    return
  }

  if (dateMode.value === 'RANGE') {
    if (!startDate.value || !endDate.value) {
      uni.showToast({
        title: '请选择完整日期范围',
        icon: 'none'
      })
      return
    }

    if (startDate.value > endDate.value) {
      uni.showToast({
        title: '结束日期不能早于开始日期',
        icon: 'none'
      })
      return
    }
  }

  appliedKeyword.value = trimmedKeyword
  filterExpanded.value = false
  loadBills()
}

function resetFilters() {
  keyword.value = ''
  appliedKeyword.value = ''
  dateMode.value = 'MONTH'
  startDate.value = ''
  endDate.value = ''
  categoryIndex.value = 0
  selectedCategoryId.value = ''

  loadBills()
}

/**
 * 只重置底部面板中的高级筛选，不清空搜索关键词。
 */
function resetAdvancedFilters() {
  dateMode.value = 'MONTH'
  startDate.value = ''
  endDate.value = ''
  categoryIndex.value = 0
  selectedCategoryId.value = ''
}

/**
 * 从首页筛选摘要中一键清除条件并重新查询。
 */
function clearAdvancedFilters() {
  resetAdvancedFilters()
  loadBills()
}

/**
 * 统一生成查询地址，首次查询和加载更多共用，
 * 避免两个地方的筛选参数不一致。
 */
function buildBillQuery(page) {
  const params = []

  if (dateMode.value === 'MONTH') {
    params.push(
      `month=${encodeURIComponent(month.value)}`
    )
  } else {
    params.push(
      `startDate=${encodeURIComponent(startDate.value)}`
    )
    params.push(
      `endDate=${encodeURIComponent(endDate.value)}`
    )
  }

  params.push(
    `transactionType=${encodeURIComponent(activeType.value)}`
  )

  if (selectedCategoryId.value) {
    params.push(
      `categoryId=${encodeURIComponent(
        selectedCategoryId.value
      )}`
    )
  }

  if (appliedKeyword.value) {
    params.push(
      `keyword=${encodeURIComponent(
        appliedKeyword.value
      )}`
    )
  }

  params.push(`page=${page}`)
  params.push(`pageSize=${pageSize}`)

  return `/api/bills?${params.join('&')}`
}

async function loadMoreBills() {
  if (
    loadingMore.value ||
    bills.value.length >= totalBills.value
  ) {
    return
  }

  loadingMore.value = true

  const nextPage = currentPage.value + 1

  try {
    const response = await request({
      url: buildBillQuery(nextPage),
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '加载更多账单失败'
      )
    }

    bills.value = [
      ...bills.value,
      ...(response.data.rows || [])
    ]

    currentPage.value = nextPage
    totalBills.value = Number(
      response.data.total || 0
    )
  } catch (error) {
    const message =
      error && (error.msg || error.message)

    uni.showToast({
      title:
        message ||
        '加载更多失败，请重试',
      icon: 'none'
    })
  } finally {
    loadingMore.value = false
  }
}
async function loadBills() {
  currentPage.value = 1
  loading.value = true
  errorText.value = ''

  try {
    const response = await request({
      url: buildBillQuery(currentPage.value),
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '账单加载失败'
      )
    }

    bills.value = response.data.rows || []
    totalBills.value = Number(
      response.data.total || 0
    )
  } catch (error) {
    errorText.value =
      (error && (error.msg || error.message)) ||
      '账单加载失败，请检查服务连接'
  } finally {
    loading.value = false
  }
}
async function loadMonthlyStatistics() {
  try {
    const response = await request({
      url: `/api/statistics/monthly?month=${month.value}`,
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(response.msg || '月度统计加载失败')
    }

    monthlyStats.value = response.data
  } catch (error) {
    console.error('月度统计加载失败', error)
  }
}
async function loadMonthlyBudget() {
  try {
    const response = await request({
      url: `/api/budgets/monthly/${month.value}`,
      method: 'GET'
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(response.msg || '预算加载失败')
    }

    monthlyBudget.value = response.data
  } catch (error) {
    console.error('首页预算加载失败', error)
  }
}

function budgetProgressWidth(ratio) {
  const percent = Math.min(100, Math.max(0, Number(ratio || 0) * 100))
  return `${percent}%`
}
function refreshHome() {
  loadBills()
  loadMonthlyStatistics()
  loadMonthlyBudget()
}

async function selectType(type) {
  if (activeType.value === type || loading.value) {
    return
  }

  activeType.value = type
  await loadCategories()
  await loadBills()
}
/**
 * 打开提醒管理页面。
 */
function openReminderPage() {
  uni.navigateTo({
    url: '/pages/reminders/index'
  })
}
/**
 * 打开通知中心。
 */
function openNotificationPage() {
  uni.navigateTo({
    url: '/pages/notifications/index'
  })
}

/**
 * 查询首页消息入口显示的未读数量。
 *
 * 加载失败不影响账单首页其他功能。
 */
async function loadUnreadNotificationCount() {
  try {
    const response = await request({
      url: '/api/notifications/unread-count',
      method: 'GET'
    })

    if (
      response.code === 1 &&
      response.data
    ) {
      unreadNotificationCount.value =
        Number(response.data.count || 0)
    }
  } catch (error) {
    console.warn('未读通知数量加载失败')
  }
}
function goToCreate() {
  uni.navigateTo({
    url: '/pages/bills/create'
  })
}
function goToEdit(billId) {
  uni.navigateTo({
    url: `/pages/bills/create?billId=${billId}`
  })
}

/**
 * 点击账单后展示编辑和删除操作。
 * 手机轻触与电脑单击使用同一套交互。
 */
function openBillActions(bill) {
  if (billActionSheetOpen.value) {
    return
  }

  billActionSheetOpen.value = true

  uni.showActionSheet({
    itemList: ['编辑账单', '删除账单'],
    success: ({ tapIndex }) => {
      if (tapIndex === 0) {
        goToEdit(bill.id)
        return
      }

      if (tapIndex === 1) {
        confirmDeleteBill(bill)
      }
    },
    complete: () => {
      billActionSheetOpen.value = false
    }
  })
}

/**
 * 700毫秒内连续点击同一笔账单两次才展示操作，
 * 同时兼容电脑双击和手机双击，避免浏览列表时误触。
 */
function handleBillDoubleTap(bill) {
  const now = Date.now()
  const isSecondTap =
    Number(lastBillTapId) === Number(bill.id) &&
    now - lastBillTapAt <= 700

  if (isSecondTap) {
    lastBillTapId = null
    lastBillTapAt = 0
    openBillActions(bill)
    return
  }

  lastBillTapId = bill.id
  lastBillTapAt = now

  uni.showToast({
    title: '再次点击可操作账单',
    icon: 'none',
    duration: 800
  })
}
function confirmDeleteBill(bill) {
  uni.showModal({
    title: '删除账单',
    content: `确定删除这笔“${bill.categoryName}”账单吗？删除后无法恢复。`,
    confirmText: '删除',
    confirmColor: '#c94f45',
    success: async (result) => {
      if (!result.confirm) {
        return
      }

      try {
        const response = await request({
          url: `/api/bills/${bill.id}`,
          method: 'DELETE'
        })

        if (response.code !== 1) {
          throw new Error(response.msg || '删除账单失败')
        }

        uni.showToast({
          title: '删除成功',
          icon: 'success'
        })

        loadBills()
        loadMonthlyStatistics()
		loadMonthlyBudget()
      } catch (error) {
        const message = error && (error.msg || error.message)
        uni.showToast({
          title: message || '删除账单失败',
          icon: 'none'
        })
      }
    }
  })
}
function onMonthChange(event) {
  month.value = event.detail.value
  loadBills()
  loadMonthlyStatistics()
  loadMonthlyBudget()
}
onShow(async () => {
  await loadCategories()
  await loadBills()
  await loadMonthlyStatistics()
  await loadMonthlyBudget()
  await loadUnreadNotificationCount()
})
</script>

<style>
page {
  min-height: 100%;
  background: #f4f7f4;
}

.page {
  min-height: 100vh;
  box-sizing: border-box;
  padding: 40rpx 36rpx 64rpx;
}

.heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 36rpx;
}

.month {
  display: block;
  margin-bottom: 10rpx;
  color: #69766e;
  font-size: 26rpx;
}

.title {
  display: block;
  color: #20352b;
  font-size: 48rpx;
  font-weight: 700;
}

.refresh-button,
.retry-button {
  margin: 0;
  padding: 0 24rpx;
  border: 1px solid #cbd8ce;
  border-radius: 8rpx;
  background: #ffffff;
  color: #287a50;
  font-size: 26rpx;
  line-height: 72rpx;
}

.refresh-button::after,
.retry-button::after,
.tab::after {
  border: none;
}

.tabs {
  display: flex;
  gap: 12rpx;
  margin-bottom: 28rpx;
}

.tab {
  flex: 1;
  height: 76rpx;
  margin: 0;
  border: 1px solid #d7dfd8;
  border-radius: 8rpx;
  background: #ffffff;
  color: #526258;
  font-size: 28rpx;
  line-height: 76rpx;
}

.tab.active {
  border-color: #287a50;
  background: #e5f0e8;
  color: #216744;
  font-weight: 600;
}

.bill-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.bill-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24rpx;
  padding: 28rpx 24rpx;
  border: 1px solid #e7efe5;
  border-radius: 16rpx;
  background: #ffffff;
}

.bill-info {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 8rpx;
}

.category {
  color: #20352b;
  font-size: 30rpx;
  font-weight: 600;
}

.remark,
.date {
  color: #69766e;
  font-size: 24rpx;
}

.amount {
  flex-shrink: 0;
  font-size: 30rpx;
  font-weight: 600;
}

.expense {
  color: #b34d43;
}

.income {
  color: #287a50;
}

.state {
  padding: 80rpx 20rpx;
  color: #69766e;
  text-align: center;
  font-size: 28rpx;
}

.retry-button {
  display: block;
  margin: 28rpx auto 0;
}
.actions {
  display: flex;
  gap: 12rpx;
}

.add-button {
  margin: 0;
  padding: 0 22rpx;
  border-radius: 8rpx;
  background: #287a50;
  color: #ffffff;
  font-size: 26rpx;
  line-height: 72rpx;
}

.add-button::after {
  border: none;
}
.month-picker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 7px 10px;
  border: 1px solid #d5e1d9;
  border-radius: 6px;
  background: #fff;
  color: #315b49;
  font-size: 14px;
}

.month-arrow {
  color: #668575;
  font-size: 12px;
}
.summary-card {
  margin-bottom: 28rpx;
  padding: 32rpx;
  border-radius: 24rpx;
  background: #4f8d61;
  color: #ffffff;
}

.summary-heading {
  display: flex;
  justify-content: space-between;
  color: rgba(255, 255, 255, 0.8);
  font-size: 24rpx;
}

.summary-totals {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24rpx;
  margin-top: 32rpx;
}

.summary-totals > view {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.summary-income {
  padding-left: 24rpx;
  border-left: 1px solid rgba(255, 255, 255, 0.25);
}

.summary-label {
  color: rgba(255, 255, 255, 0.75);
  font-size: 24rpx;
}

.summary-amount {
  font-size: 40rpx;
  font-weight: 700;
}
.brand-header {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-bottom: 32rpx;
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
  min-width: 0;
  flex: 1;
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
.edit-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 16rpx;
  border: 1px solid #d7e3d8;
  border-radius: 8rpx;
  background: #ffffff;
  color: #417553;
  font-size: 22rpx;
  line-height: 56rpx;
}

.edit-button::after {
  border: none;
}
.delete-button {
  flex-shrink: 0;
  margin: 0;
  padding: 0 16rpx;
  border: 1px solid #ead3d0;
  border-radius: 8rpx;
  background: #ffffff;
  color: #c94f45;
  font-size: 22rpx;
  line-height: 56rpx;
}

.delete-button::after {
  border: none;
}
.bill-right {
  display: flex;
  flex-shrink: 0;
  flex-direction: column;
  align-items: flex-end;
  gap: 16rpx;
}

.bill-actions {
  display: flex;
  gap: 12rpx;
}
.load-more-button {
  display: block;
  margin: 24rpx auto 0;
  padding: 0 28rpx;
  border: 1px solid #d7e3d8;
  border-radius: 8rpx;
  background: #ffffff;
  color: #417553;
  font-size: 24rpx;
  line-height: 68rpx;
}

.load-more-button::after {
  border: none;
}
.category-picker {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 72rpx;
  margin-bottom: 24rpx;
  padding: 0 20rpx;
  border: 1px solid #d7dfd8;
  border-radius: 8rpx;
  background: #ffffff;
  color: #315c42;
  font-size: 26rpx;
}
.budget-summary {
  margin-bottom: 28rpx;
  padding: 24rpx 28rpx;
  border: 1px solid #e7efe5;
  border-radius: 16rpx;
  background: #ffffff;
  color: #315c42;
}

.budget-summary-heading,
.budget-summary-amounts {
  display: flex;
  justify-content: space-between;
  gap: 16rpx;
}

.budget-summary-heading {
  font-size: 26rpx;
  font-weight: 600;
}

.budget-summary-amounts,
.budget-total {
  color: #69766e;
  font-size: 22rpx;
}

.budget-summary-amounts {
  margin-top: 16rpx;
}

.budget-progress-track {
  height: 12rpx;
  margin-top: 16rpx;
  overflow: hidden;
  border-radius: 6rpx;
  background: #eef5ec;
}

.budget-progress-fill {
  height: 100%;
  border-radius: 6rpx;
  background: #a9d4ad;
}

.budget-total {
  display: block;
  margin-top: 10rpx;
  text-align: right;
}
.header-shortcuts {
  display: flex;
  flex-shrink: 0;
  gap: 12rpx;
}

.shortcut-entry {
  position: relative;
  display: flex;
  width: 76rpx;
  height: 76rpx;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2rpx;
  border: 1px solid #e0eadf;
  border-radius: 22rpx;
  background: #ffffff;
  color: #617265;
  box-shadow:
    0 5rpx 16rpx
    rgba(65, 117, 83, 0.07);
}

.shortcut-entry:active {
  background: #edf6e9;
  transform: scale(0.97);
}

.shortcut-icon {
  font-size: 27rpx;
  line-height: 1.1;
}

.shortcut-label {
  font-size: 17rpx;
}

.unread-badge {
  position: absolute;
  top: -8rpx;
  right: -8rpx;
  min-width: 30rpx;
  height: 30rpx;
  box-sizing: border-box;
  padding: 0 8rpx;
  border: 3rpx solid #f4f7f4;
  border-radius: 18rpx;
  background: #e46f61;
  color: #ffffff;
  text-align: center;
  font-size: 17rpx;
  font-weight: 700;
  line-height: 27rpx;
}
.filter-panel {
  margin-bottom: 28rpx;
  padding: 22rpx;
  border: 1px solid #e1e8df;
  border-radius: 16rpx;
  background: #ffffff;
}

.search-row {
  display: flex;
  gap: 12rpx;
}

.search-input {
  height: 72rpx;
  box-sizing: border-box;
  padding: 0 20rpx;
  flex: 1;
  border: 1px solid #d7dfd8;
  border-radius: 10rpx;
  background: #fafcf9;
  color: #344239;
  font-size: 25rpx;
}

.search-button {
  width: 116rpx;
  margin: 0;
  padding: 0;
  border: none;
  border-radius: 10rpx;
  background: #668d6b;
  color: #ffffff;
  font-size: 25rpx;
  line-height: 72rpx;
}

.search-button::after,
.reset-filter-button::after,
.apply-filter-button::after {
  border: none;
}

.date-mode-tabs {
  display: flex;
  margin-top: 20rpx;
  padding: 5rpx;
  border-radius: 11rpx;
  background: #eef2ec;
}

.date-mode-item {
  padding: 14rpx 0;
  flex: 1;
  border-radius: 9rpx;
  color: #7c877f;
  text-align: center;
  font-size: 24rpx;
}

.date-mode-item.active {
  background: #ffffff;
  color: #416149;
  font-weight: 600;
}

.date-range {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-top: 18rpx;
}

.date-range picker {
  min-width: 0;
  flex: 1;
}

.date-picker {
  display: flex;
  padding: 16rpx;
  flex-direction: column;
  gap: 5rpx;
  border: 1px solid #d7dfd8;
  border-radius: 10rpx;
  color: #45564a;
  font-size: 23rpx;
}

.date-caption {
  color: #929a94;
  font-size: 19rpx;
}

.date-separator {
  color: #8c968f;
  font-size: 22rpx;
}

.filter-panel .category-picker {
  margin: 18rpx 0 0;
}

.filter-actions {
  display: flex;
  gap: 14rpx;
  margin-top: 18rpx;
}

.reset-filter-button,
.apply-filter-button {
  margin: 0;
  flex: 1;
  border-radius: 10rpx;
  font-size: 25rpx;
  line-height: 72rpx;
}

.reset-filter-button {
  border: 1px solid #d7dfd8;
  background: #ffffff;
  color: #667069;
}

.apply-filter-button {
  border: none;
  background: #668d6b;
  color: #ffffff;
}
.ai-bill-button {
  margin: 0;
  padding: 0 20rpx;
  border: 1px solid #b9d0bc;
  border-radius: 8rpx;
  background: #edf5eb;
  color: #416149;
  font-size: 25rpx;
  line-height: 72rpx;
}

.ai-bill-button::after {
  border: none;
}

/* 账单首页：信息优先，弱化装饰与低频操作。 */
.heading-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}

.eyebrow {
  margin-bottom: 6rpx;
  color: #89928c;
  font-size: 21rpx;
}

.title {
  color: #2f3933;
  font-size: 36rpx;
  font-weight: 650;
  letter-spacing: -1rpx;
}

.month-picker {
  align-self: flex-start;
  margin-top: 15rpx;
  padding: 0;
  border: 0;
  background: transparent;
  color: #617066;
  font-size: 24rpx;
}

.filter-panel {
  margin-bottom: 30rpx;
  padding: 0;
  border: 0;
  background: transparent;
}

.search-row {
  display: flex;
  height: 76rpx;
  align-items: center;
  gap: 0;
  overflow: hidden;
  border: 1px solid #e1e6e1;
  border-radius: 18rpx;
  background: #ffffff;
}

.search-input {
  height: 100%;
  padding: 0 22rpx;
  border: 0;
  border-radius: 0;
  background: transparent;
  font-size: 24rpx;
}

.search-action,
.filter-trigger {
  display: flex;
  height: 42rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  padding: 0 20rpx;
  color: #5d6c62;
  font-size: 23rpx;
}

.search-action {
  border-left: 1px solid #edf0ed;
}

.filter-trigger {
  gap: 5rpx;
  padding-left: 8rpx;
  color: #728078;
}

.filter-trigger.active {
  color: #496153;
}

.filter-arrow {
  color: #98a19b;
  font-size: 18rpx;
}

.advanced-filter {
  margin-top: 14rpx;
  padding: 20rpx;
  border: 1px solid #e5e9e5;
  border-radius: 18rpx;
  background: #ffffff;
}

.advanced-filter .date-mode-tabs {
  margin-top: 0;
}

.bill-list-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 2rpx 2rpx 14rpx;
  color: #39443e;
  font-size: 27rpx;
  font-weight: 600;
}

.gesture-hint {
  color: #9aa29d;
  font-size: 19rpx;
  font-weight: 400;
}

.bill-list {
  gap: 0;
  overflow: hidden;
  border: 1px solid #e5e9e5;
  border-radius: 18rpx;
  background: #ffffff;
}

.bill-row {
  justify-content: flex-start;
  gap: 18rpx;
  padding: 23rpx 22rpx;
  border: 0;
  border-bottom: 1px solid #edf0ed;
  border-radius: 0;
  background: transparent;
}

.bill-row:last-child {
  border-bottom: 0;
}

.bill-row:active {
  background: #f6f8f6;
}

.category-mark {
  display: flex;
  width: 64rpx;
  height: 64rpx;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  border-radius: 18rpx;
  background: #f1f7ed;
  color: #526f49;
  font-size: 25rpx;
  font-weight: 600;
}

.bill-info {
  flex: 1;
  gap: 7rpx;
}

.bill-main-line {
  display: flex;
  min-width: 0;
  align-items: baseline;
  gap: 12rpx;
}

.category {
  color: #344038;
  font-size: 27rpx;
  font-weight: 600;
}

.date {
  color: #a0a7a2;
  font-size: 19rpx;
}

.remark {
  overflow: hidden;
  color: #8b948e;
  font-size: 21rpx;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bill-right {
  margin-left: auto;
  align-self: center;
}

.amount {
  color: #38443c;
  font-size: 27rpx;
  font-weight: 650;
}

.expense {
  color: #775b57;
}

.income {
  color: #557060;
}

@media (max-width: 380px) {
  .heading {
    align-items: flex-start;
    gap: 16rpx;
  }

  .actions {
    flex-direction: column;
  }

  .ai-bill-button,
  .add-button {
    line-height: 60rpx;
  }
}

/* 第二轮：筛选脱离账单流，页面只展示搜索和已生效条件。 */
.heading-copy {
  position: relative;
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
  font-size: 33rpx;
  font-weight: 630;
}

.page-description {
  margin-top: 5rpx;
  color: #929b95;
  font-size: 20rpx;
}

.month-picker {
  gap: 10rpx;
  margin-top: 13rpx;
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

.search-action {
  gap: 8rpx;
}

.search-icon {
  position: relative;
  width: 18rpx;
  height: 18rpx;
  border: 2rpx solid #77837b;
  border-radius: 50%;
}

.search-icon::after {
  position: absolute;
  right: -7rpx;
  bottom: -4rpx;
  width: 8rpx;
  height: 2rpx;
  background: #77837b;
  content: '';
  transform: rotate(45deg);
  transform-origin: left center;
}

.filter-trigger {
  position: relative;
  gap: 8rpx;
  padding-right: 18rpx;
  padding-left: 14rpx;
}

.filter-icon {
  display: flex;
  width: 22rpx;
  flex-direction: column;
  gap: 4rpx;
}

.filter-icon view {
  height: 2rpx;
  border-radius: 2rpx;
  background: #7d8981;
}

.filter-icon view:nth-child(2) {
  width: 15rpx;
}

.filter-icon view:nth-child(3) {
  width: 9rpx;
}

.filter-badge {
  position: absolute;
  top: 2rpx;
  right: 8rpx;
  width: 9rpx;
  height: 9rpx;
  border: 2rpx solid #ffffff;
  border-radius: 50%;
  background: #82a96f;
}

.active-filters {
  display: flex;
  align-items: center;
  gap: 10rpx;
  margin-top: 12rpx;
  overflow-x: auto;
  white-space: nowrap;
}

.filter-chip {
  padding: 8rpx 13rpx;
  border-radius: 12rpx;
  background: #f1f7ed;
  color: #5d6e63;
  font-size: 19rpx;
}

.clear-filter-link {
  padding: 8rpx 4rpx;
  color: #8b6d67;
  font-size: 19rpx;
}

.filter-mask {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 350;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32rpx;
  background: rgba(39, 48, 42, 0.34);
}

.filter-sheet {
  width: 100%;
  max-width: 520px;
  padding: 26rpx;
  border-radius: 22rpx;
  background: #ffffff;
}

.filter-sheet-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 22rpx;
}

.filter-sheet-title,
.filter-field-label,
.filter-field-value {
  display: block;
}

.filter-sheet-title {
  color: #354039;
  font-size: 28rpx;
  font-weight: 630;
}

.filter-close {
  padding: 3rpx 8rpx;
  color: #89938c;
  font-size: 39rpx;
  line-height: 1;
}

.filter-group-label {
  display: block;
  margin-bottom: 10rpx;
  color: #8a968e;
  font-size: 20rpx;
}

.filter-sheet .date-mode-tabs {
  display: inline-flex !important;
  width: auto;
  gap: 10rpx;
  margin: 0;
  padding: 0 !important;
  background: transparent !important;
}

.filter-sheet .date-mode-item {
  min-width: 104rpx;
  padding: 11rpx 20rpx !important;
  flex: none !important;
  border: 1px solid #e0e9db !important;
  border-radius: 13rpx !important;
  background: #ffffff !important;
  color: #68776f !important;
  font-size: 21rpx;
}

.filter-sheet .date-mode-item.active {
  border-color: #a9c98f !important;
  background: #f1f7ed !important;
  color: #526f49 !important;
  box-shadow: none !important;
}

.filter-sheet .category-picker {
  min-height: 72rpx;
  margin: 22rpx 0 0;
  padding: 0 17rpx;
  border-color: #e0e5e0;
  border-radius: 14rpx;
}

.filter-field-label {
  color: #929b95;
  font-size: 19rpx;
}

.filter-field-value {
  margin-top: 2rpx;
  color: #4d5a52;
  font-size: 23rpx;
}

.picker-action {
  padding: 8rpx 13rpx;
  border-radius: 11rpx;
  background: #f1f7ed;
  color: #607166;
  font-size: 20rpx;
}

.filter-sheet .filter-actions {
  justify-content: flex-end;
  margin-top: 24rpx;
}

.filter-sheet .reset-filter-button,
.filter-sheet .apply-filter-button {
  flex: 0 0 auto;
  line-height: 66rpx;
}

.filter-sheet .reset-filter-button {
  padding: 0 18rpx;
  border-color: transparent !important;
  background: transparent !important;
  color: #7c8880 !important;
}

.filter-sheet .apply-filter-button {
  min-width: 176rpx;
  padding: 0 30rpx;
  border-color: #a9c98f !important;
  background: #a9c98f !important;
  color: #2e4229 !important;
}

@media (max-width: 600px) {
  .filter-mask {
    align-items: flex-end;
    padding: 0;
  }

  .filter-sheet {
    max-width: none;
    padding: 28rpx 26rpx calc(28rpx + env(safe-area-inset-bottom));
    border-radius: 26rpx 26rpx 0 0;
  }
}
</style>
