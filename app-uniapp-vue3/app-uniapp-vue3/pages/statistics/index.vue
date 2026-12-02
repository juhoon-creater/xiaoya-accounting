<template>
  <view class="page">
    <view class="heading">
      <view class="heading-copy">
        <text class="title">统计分析</text>
        <text class="page-description">本月收支与消费结构</text>
      </view>
      <picker
        mode="date"
        fields="month"
        :value="month"
        @change="onMonthChange"
      >
        <view class="month-picker">
          <view class="calendar-icon"></view>
          <text>{{ month.replace('-', '年') }}月</text>
        </view>
      </picker>
    </view>

    <view v-if="loading" class="state">正在加载统计数据...</view>
    <view v-else-if="errorText" class="state">{{ errorText }}</view>

    <template v-else>
      <view class="summary-card">
        <view class="balance-summary">
          <text class="summary-label">本月结余</text>
          <text class="balance-amount">¥{{ Number(stats.balance).toFixed(2) }}</text>
        </view>
        <view class="summary-divider"></view>
        <view class="summary-side">
          <view class="summary-item">
            <text class="summary-label">收入</text>
            <text class="summary-amount income-text">+ ¥{{ Number(stats.totalIncome).toFixed(2) }}</text>
          </view>
          <view class="summary-item">
            <text class="summary-label">支出</text>
            <text class="summary-amount expense-text">- ¥{{ Number(stats.totalExpense).toFixed(2) }}</text>
          </view>
        </view>
      </view>
	  <view
	    class="ai-report-entry"
	    @click="openReportPage"
	  >
	    <view>
	      <text class="ai-report-title">
	        智能消费分析
	      </text>

	      <text class="ai-report-description">
	        看看本月消费特点和改进建议
	      </text>
	    </view>

	    <text class="ai-report-arrow">
	      ›
	    </text>
	  </view>
<view class="section-title trend-section-title">
  <view>
    <text class="section-heading">近六个月</text>
    <text class="section-description">收入与支出变化</text>
  </view>
  <view class="trend-legend">
    <text class="legend-item income-legend">收入</text>
    <text class="legend-item expense-legend">支出</text>
  </view>
</view>

<view v-if="trend.length" class="trend-chart-card">
  <view class="trend-chart">
  <view
    v-for="item in trend"
    :key="item.month"
    class="trend-column"
  >
    <view class="trend-bars">
      <view class="bar-slot">
        <view
          class="trend-bar income-bar"
          :style="{ height: getTrendBarHeight(item.income) }"
        ></view>
      </view>
      <view class="bar-slot">
        <view
          class="trend-bar expense-bar"
          :style="{ height: getTrendBarHeight(item.expense) }"
        ></view>
      </view>
    </view>
    <text class="trend-month">{{ formatTrendMonthShort(item.month) }}</text>
  </view>
  </view>
  <view class="trend-latest">
    <text>{{ formatTrendMonth(trend[trend.length - 1].month) }}</text>
    <text>收入 ¥{{ Number(trend[trend.length - 1].income).toFixed(2) }}</text>
    <text>支出 ¥{{ Number(trend[trend.length - 1].expense).toFixed(2) }}</text>
  </view>
</view>

<view v-else class="state small-state">
  近 6 个月暂无趋势数据
</view>
      <view class="section-title">
        <text>支出分类</text>
        <text class="bill-count">{{ stats.billCount }} 笔账单</text>
      </view>

      <view v-if="stats.expenseByCategory.length" class="category-list">
        <view
          v-for="item in stats.expenseByCategory"
          :key="item.categoryId"
          class="category-row"
        >
          <view class="category-heading">
            <text class="category-name">{{ item.categoryName }}</text>
            <text class="category-amount">¥{{ Number(item.amount).toFixed(2) }}</text>
          </view>
          <view class="bar-track">
            <view
              class="bar-fill"
              :style="{ width: `${Number(item.ratio) * 100}%` }"
            ></view>
          </view>
          <text class="category-ratio">
            {{ Math.round(Number(item.ratio) * 100) }}%
          </text>
        </view>
      </view>

      <view v-else class="state">本月暂无支出分类数据</view>
	  <view class="section-title mood-title">
	    <text>消费心情</text>
	    <text class="section-description">了解情绪与消费的关系</text>
	  </view>

	  <view v-if="stats.expenseByMood.length" class="mood-list">
	    <view
	      v-for="item in stats.expenseByMood"
	      :key="item.mood"
	      class="mood-row"
	    >
	      <view class="mood-heading">
	        <view>
	          <text class="mood-name">
	            {{ item.mood || '未记录' }}
	          </text>

	          <text class="mood-count">
	            {{ item.billCount }} 笔
	          </text>
	        </view>

	        <text class="mood-amount">
	          ¥{{ Number(item.amount).toFixed(2) }}
	        </text>
	      </view>

	      <view class="bar-track">
	        <view
	          class="bar-fill mood-fill"
	          :style="{ width: `${getRatioPercent(item.ratio)}%` }"
	        ></view>
	      </view>

	      <text class="category-ratio">
	        {{ getRatioPercent(item.ratio) }}%
	      </text>
	    </view>
	  </view>

	  <view v-else class="state small-state">
	    本月账单暂未记录消费心情
	  </view>
    </template>
	<BottomNav active-page="statistics" />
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

function createEmptyStats() {
  return {
    totalIncome: '0.00',
    totalExpense: '0.00',
    balance: '0.00',
    billCount: 0,
    expenseByCategory: [],
    expenseByMood: []
  }
}

const month = ref(getCurrentMonth())
const stats = ref(createEmptyStats())
const trend = ref([])
const loading = ref(false)
const errorText = ref('')

// 找出趋势中的最大金额，用来计算每根进度条的相对长度
const maxTrendAmount = computed(() => {
  const amounts = trend.value.flatMap(item => [
    Number(item.income) || 0,
    Number(item.expense) || 0
  ])

  return Math.max(1, ...amounts)
})

// 计算所选月份向前第 5 个月，和当前月组成连续 6 个月
function getTrendStartMonth(endMonth) {
  const [year, monthNumber] = endMonth.split('-').map(Number)
  const date = new Date(year, monthNumber - 1, 1)

  date.setMonth(date.getMonth() - 5)

  return `${date.getFullYear()}-${String(
    date.getMonth() + 1
  ).padStart(2, '0')}`
}

function getTrendBarHeight(amount) {
  const value = Number(amount) || 0
  if (value <= 0) {
    return '4rpx'
  }

  return `${Math.max(8, Math.min(100, (value / maxTrendAmount.value) * 100))}%`
}

function getRatioPercent(ratio) {
  const value = Number(ratio) * 100

  if (!Number.isFinite(value)) {
    return 0
  }

  return Math.round(Math.max(0, Math.min(100, value)))
}

function formatTrendMonth(value) {
  if (!value || !value.includes('-')) {
    return value || ''
  }

  const [year, monthNumber] = value.split('-')
  return `${year}年${monthNumber}月`
}

function formatTrendMonthShort(value) {
  if (!value || !value.includes('-')) {
    return value || ''
  }

  return `${Number(value.split('-')[1])}月`
}

// 查询当前选择月份的汇总、分类和心情统计
async function loadStatistics() {
  const response = await request({
    url: `/api/statistics/monthly?month=${encodeURIComponent(month.value)}`,
    method: 'GET'
  })

  if (response.code !== 1 || !response.data) {
    throw new Error(response.msg || '统计数据加载失败')
  }

  stats.value = {
    ...createEmptyStats(),
    ...response.data,
    expenseByCategory: Array.isArray(response.data.expenseByCategory)
      ? response.data.expenseByCategory
      : [],
    expenseByMood: Array.isArray(response.data.expenseByMood)
      ? response.data.expenseByMood
      : []
  }
}

// 查询包括当前月份在内的近 6 个月趋势
async function loadTrend() {
  const startMonth = getTrendStartMonth(month.value)

  const response = await request({
    url:
      '/api/statistics/trend' +
      `?startMonth=${encodeURIComponent(startMonth)}` +
      `&endMonth=${encodeURIComponent(month.value)}`,
    method: 'GET'
  })

  if (response.code !== 1 || !Array.isArray(response.data)) {
    throw new Error(response.msg || '趋势数据加载失败')
  }

  trend.value = response.data
}

async function loadPageData() {
  loading.value = true
  errorText.value = ''

  try {
    // 月度统计是页面的核心数据，失败时显示错误信息
    await loadStatistics()

    try {
      // 趋势属于附加数据，失败时不影响分类和心情统计
      await loadTrend()
    } catch (error) {
      console.warn('趋势数据加载失败：', error?.message || error)
      trend.value = []
    }
  } catch (error) {
    stats.value = createEmptyStats()
    trend.value = []

    errorText.value =
      error?.msg ||
      error?.message ||
      '统计数据加载失败，请检查服务连接'
  } finally {
    loading.value = false
  }
}

function onMonthChange(event) {
  month.value = event.detail.value
  loadPageData()
}

function openReportPage() {
  uni.navigateTo({
    url:
      '/pages/reports/index' +
      `?month=${encodeURIComponent(month.value)}`
  })
}

onShow(() => {
  loadPageData()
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
	  padding: 40rpx 36rpx 64rpx;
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
	.section-title,
	.category-heading {
	  display: flex;
	  align-items: center;
	  justify-content: space-between;
	}

	.heading {
	  justify-content: flex-start;
	  gap: 24rpx;
	  margin-bottom: 28rpx;
	}

	.title {
	  color: #20352b;
	  font-size: 40rpx;
	  font-weight: 700;
	}

	.month-picker {
	  display: flex;
	  align-items: center;
	  gap: 10rpx;
	  color: #315c42;
	  font-size: 26rpx;
	}

	.month-arrow,
	.bill-count,
	.category-ratio {
	  color: #8a968d;
	  font-size: 22rpx;
	}

	.summary-card {
	  display: grid;
	  grid-template-columns: repeat(3, 1fr);
	  gap: 16rpx;
	  margin-bottom: 40rpx;
	  padding: 28rpx 20rpx;
	  border-radius: 20rpx;
	  background: #4f8d61;
	  color: #ffffff;
	}

	.summary-item {
	  display: flex;
	  min-width: 0;
	  flex-direction: column;
	  gap: 12rpx;
	}

	.summary-label {
	  color: rgba(255, 255, 255, 0.78);
	  font-size: 22rpx;
	}

	.summary-amount {
	  overflow-wrap: anywhere;
	  font-size: 26rpx;
	  font-weight: 700;
	}

	.section-title {
	  margin-bottom: 20rpx;
	  color: #315c42;
	  font-size: 30rpx;
	  font-weight: 600;
	}

	.category-list {
	  display: flex;
	  flex-direction: column;
	  gap: 16rpx;
	}

	.category-row {
	  padding: 24rpx;
	  border: 1px solid #e7efe5;
	  border-radius: 16rpx;
	  background: #ffffff;
	}

	.category-name {
	  color: #315c42;
	  font-size: 28rpx;
	  font-weight: 600;
	}

	.category-amount {
	  color: #526258;
	  font-size: 26rpx;
	}

	.bar-track {
	  height: 12rpx;
	  margin-top: 18rpx;
	  overflow: hidden;
	  border-radius: 6rpx;
	  background: #eef5ec;
	}

	.bar-fill {
	  height: 100%;
	  border-radius: 6rpx;
	  background: #a9d4ad;
	}

	.category-ratio {
	  display: block;
	  margin-top: 10rpx;
	  text-align: right;
	}

	.state {
	  padding: 64rpx 20rpx;
	  color: #8a968d;
	  text-align: center;
	  font-size: 26rpx;
	}
	.ai-report-entry {
	  display: flex;
	  align-items: center;
	  justify-content: space-between;
	  margin-bottom: 36rpx;
	  padding: 26rpx;
	  border: 1px solid #dfe9dc;
	  border-radius: 16rpx;
	  background: #ffffff;
	}

	.ai-report-title,
	.ai-report-description {
	  display: block;
	}

	.ai-report-title {
	  color: #315c42;
	  font-size: 28rpx;
	  font-weight: 600;
	}

	.ai-report-description {
	  margin-top: 8rpx;
	  color: #8a968d;
	  font-size: 22rpx;
	}

	.ai-report-arrow {
	  color: #9ba69d;
	  font-size: 42rpx;
	}
	.section-description,
	.trend-count {
	  color: #8a968d;
	  font-size: 22rpx;
	  font-weight: 400;
	}

	.trend-list,
	.mood-list {
	  display: flex;
	  flex-direction: column;
	  gap: 16rpx;
	  margin-bottom: 40rpx;
	}

	.trend-row,
	.mood-row {
	  padding: 24rpx;
	  border: 1px solid #e7efe5;
	  border-radius: 16rpx;
	  background: #ffffff;
	}

	.trend-heading,
	.trend-line,
	.mood-heading {
	  display: flex;
	  align-items: center;
	}

	.trend-heading,
	.mood-heading {
	  justify-content: space-between;
	}

	.trend-heading {
	  margin-bottom: 20rpx;
	}

	.trend-month {
	  color: #315c42;
	  font-size: 27rpx;
	  font-weight: 600;
	}

	.trend-line {
	  gap: 14rpx;
	  margin-top: 14rpx;
	}

	.trend-label {
	  width: 56rpx;
	  flex-shrink: 0;
	  font-size: 22rpx;
	}

	.income-label {
	  color: #4f8d61;
	}

	.expense-label {
	  color: #d17a65;
	}

	.trend-track {
	  height: 12rpx;
	  overflow: hidden;
	  flex: 1;
	  border-radius: 6rpx;
	  background: #eef3ec;
	}

	.trend-fill {
	  height: 100%;
	  border-radius: 6rpx;
	}

	.income-fill {
	  background: #8fc79a;
	}

	.expense-fill {
	  background: #e7a18f;
	}

	.trend-amount {
	  width: 150rpx;
	  flex-shrink: 0;
	  color: #526258;
	  text-align: right;
	  font-size: 22rpx;
	}

	.mood-title {
	  margin-top: 40rpx;
	}

	.mood-name {
	  color: #315c42;
	  font-size: 28rpx;
	  font-weight: 600;
	}

	.mood-count {
	  margin-left: 16rpx;
	  color: #8a968d;
	  font-size: 22rpx;
	}

	.mood-amount {
	  color: #526258;
	  font-size: 26rpx;
	}

	.mood-fill {
	  background: #b8d9a8;
	}

	.small-state {
	  padding: 34rpx 20rpx 44rpx;
	}

	/* 统计页：突出结余，用一张图完成六个月横向比较。 */
	.heading {
	  align-items: flex-end;
	  justify-content: space-between;
	  gap: 20rpx;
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
	  color: #2f3933;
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
	  display: flex;
	  align-items: stretch;
	  gap: 24rpx;
	  margin-bottom: 26rpx;
	  padding: 28rpx;
	  border: 1px solid #dfe6df;
	  border-radius: 20rpx;
	  background: #f1f7ed;
	  color: #334038;
	}

	.balance-summary {
	  display: flex;
	  min-width: 0;
	  flex: 1.15;
	  flex-direction: column;
	  justify-content: center;
	  gap: 10rpx;
	}

	.balance-amount {
	  color: #334038;
	  font-size: 39rpx;
	  font-weight: 680;
	}

	.summary-divider {
	  width: 1px;
	  background: #d9e1da;
	}

	.summary-side {
	  display: flex;
	  min-width: 0;
	  flex: 1;
	  flex-direction: column;
	  justify-content: center;
	  gap: 18rpx;
	}

	.summary-item {
	  gap: 4rpx;
	}

	.summary-label {
	  color: #79847d;
	  font-size: 20rpx;
	}

	.summary-amount {
	  color: #47544c;
	  font-size: 23rpx;
	  font-weight: 600;
	}

	.income-text {
	  color: #557060;
	}

	.expense-text {
	  color: #7a5e59;
	}

	.trend-section-title > view:first-child {
	  display: flex;
	  flex-direction: column;
	  gap: 5rpx;
	}

	.section-heading {
	  color: #354039;
	  font-size: 28rpx;
	  font-weight: 620;
	}

	.trend-legend {
	  display: flex;
	  gap: 18rpx;
	}

	.legend-item {
	  position: relative;
	  padding-left: 17rpx;
	  color: #7d8781;
	  font-size: 19rpx;
	  font-weight: 400;
	}

	.legend-item::before {
	  position: absolute;
	  top: 50%;
	  left: 0;
	  width: 9rpx;
	  height: 9rpx;
	  border-radius: 50%;
	  content: '';
	  transform: translateY(-50%);
	}

	.income-legend::before {
	  background: #82a96f;
	}

	.expense-legend::before {
	  background: #f4ddd6;
	}

	.trend-chart-card {
	  margin-bottom: 38rpx;
	  padding: 28rpx 22rpx 20rpx;
	  border: 1px solid #e2e7e2;
	  border-radius: 20rpx;
	  background: #ffffff;
	}

	.trend-chart {
	  display: flex;
	  height: 250rpx;
	  align-items: flex-end;
	  justify-content: space-around;
	  border-bottom: 1px solid #e9ede9;
	  background-image: linear-gradient(to bottom, #edf0ed 1px, transparent 1px);
	  background-size: 100% 33.33%;
	}

	.trend-column {
	  display: flex;
	  height: 100%;
	  flex: 1;
	  flex-direction: column;
	  align-items: center;
	  justify-content: flex-end;
	  gap: 10rpx;
	}

	.trend-bars {
	  display: flex;
	  width: 100%;
	  height: 198rpx;
	  align-items: flex-end;
	  justify-content: center;
	  gap: 6rpx;
	}

	.bar-slot {
	  display: flex;
	  width: 15rpx;
	  height: 100%;
	  align-items: flex-end;
	}

	.trend-bar {
	  width: 100%;
	  min-height: 4rpx;
	  border-radius: 7rpx 7rpx 2rpx 2rpx;
	}

	.income-bar {
	  background: #82a96f;
	}

	.expense-bar {
	  background: #f4ddd6;
	}

	.trend-month {
	  color: #879089;
	  font-size: 19rpx;
	  font-weight: 400;
	}

	.trend-latest {
	  display: flex;
	  flex-wrap: wrap;
	  gap: 8rpx 22rpx;
	  margin-top: 18rpx;
	  color: #79837d;
	  font-size: 20rpx;
	}

	.trend-latest text:first-child {
	  width: 100%;
	  color: #4b5850;
	  font-weight: 600;
	}

	@media (max-width: 380px) {
	  .heading {
	    align-items: flex-start;
	    flex-direction: column;
	  }

	  .summary-card {
	    gap: 18rpx;
	    padding: 24rpx 20rpx;
	  }

	  .balance-amount {
	    font-size: 33rpx;
	  }
	}

</style>
