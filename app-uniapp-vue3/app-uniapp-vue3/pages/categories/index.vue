<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        分类管理
      </text>

      <view
        class="add-button"
        @click="openCreatePage"
      >
        新增
      </view>
    </view>

    <view class="type-tabs">
      <view
        class="type-tab"
        :class="{ active: activeType === 'EXPENSE' }"
        @click="changeType('EXPENSE')"
      >
        支出
      </view>

      <view
        class="type-tab"
        :class="{ active: activeType === 'INCOME' }"
        @click="changeType('INCOME')"
      >
        收入
      </view>
    </view>

    <view v-if="loading" class="state">
      正在加载分类...
    </view>

    <view v-else-if="errorText" class="state">
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadCategories"
      >
        重新加载
      </button>
    </view>

    <template v-else>
      <text class="section-title">
        我的分类
      </text>

      <view
        v-if="customCategories.length"
        class="category-list"
      >
        <view
          v-for="item in customCategories"
          :key="item.id"
          class="category-row editable-row"
          @click="openEditPage(item)"
        >
          <view class="category-content">
            <text class="category-name">
              {{ item.name }}
            </text>

            <text class="category-description">
              排序：{{ item.sortOrder }}
            </text>
          </view>

          <view class="row-action">
            <text
              v-if="!item.active"
              class="inactive-tag"
            >
              已停用
            </text>

            <text class="category-arrow">
              ›
            </text>
          </view>
        </view>
      </view>

      <view v-else class="empty-section">
        还没有自定义分类
      </view>
      <text class="section-title system-title">
        系统分类
      </text>

      <view class="category-list">
        <view
          v-for="item in systemCategories"
          :key="item.id"
          class="category-row"
        >
          <view class="category-content">
            <text class="category-name">
              {{ item.name }}
            </text>

            <text class="category-description">
              系统提供
            </text>
          </view>

          <text class="system-tag">
            系统
          </text>
        </view>
      </view>
    </template>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

const activeType = ref('EXPENSE')
const categories = ref([])
const loading = ref(false)
const errorText = ref('')

const systemCategories = computed(() => {
  return categories.value.filter(
    item => item.system
  )
})

const customCategories = computed(() => {
  return categories.value.filter(
    item => !item.system
  )
})

async function loadCategories() {
  loading.value = true
  errorText.value = ''

  try {
    const response = await request({
      url:
        `/api/categories?type=${activeType.value}` +
        '&includeInactive=true',
      method: 'GET'
    })

    if (
      response.code !== 1 ||
      !Array.isArray(response.data)
    ) {
      throw new Error(
        response.msg || '分类加载失败'
      )
    }

    categories.value = response.data
  } catch (error) {
    errorText.value =
      (error && (error.msg || error.message)) ||
      '分类加载失败，请重试'
  } finally {
    loading.value = false
  }
}

function changeType(type) {
  if (activeType.value === type) {
    return
  }

  activeType.value = type
  loadCategories()
}

function openCreatePage() {
  uni.navigateTo({
    url:
      '/pages/categories/create' +
      `?type=${activeType.value}`
  })
}

function goBack() {
  uni.navigateBack()
}
function openEditPage(item) {
  uni.navigateTo({
    url: `/pages/categories/edit?id=${item.id}`
  })
}

onShow(() => {
  loadCategories()
})
</script>

<style>
page {
  min-height: 100%;
  background: #f5f7f3;
}

.page {
  min-height: 100vh;
  box-sizing: border-box;
  padding: 36rpx 32rpx 60rpx;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 34rpx;
}

.back-button {
  display: flex;
  width: 64rpx;
  height: 64rpx;
  align-items: center;
  justify-content: center;
  color: #496b51;
  font-size: 52rpx;
}

.page-title {
  color: #344239;
  font-size: 34rpx;
  font-weight: 600;
}

.add-button {
  padding: 12rpx 20rpx;
  color: #52775a;
  font-size: 25rpx;
}

.type-tabs {
  display: flex;
  padding: 6rpx;
  border-radius: 14rpx;
  background: #e8ede6;
}

.type-tab {
  padding: 18rpx 0;
  flex: 1;
  border-radius: 11rpx;
  color: #7c877f;
  text-align: center;
  font-size: 27rpx;
}

.type-tab.active {
  background: #ffffff;
  color: #416149;
  font-weight: 600;
}

.section-title {
  display: block;
  margin: 36rpx 8rpx 14rpx;
  color: #7d877f;
  font-size: 24rpx;
}

.system-title {
  margin-top: 42rpx;
}

.category-list {
  overflow: hidden;
  border: 1px solid #e4ebe1;
  border-radius: 18rpx;
  background: #ffffff;
}

.category-row {
  display: flex;
  min-height: 96rpx;
  align-items: center;
  justify-content: space-between;
  padding: 12rpx 26rpx;
}

.category-row + .category-row {
  border-top: 1px solid #edf1eb;
}

.category-content {
  display: flex;
  flex-direction: column;
}

.category-name {
  color: #344239;
  font-size: 28rpx;
}

.category-description {
  margin-top: 6rpx;
  color: #9aa19c;
  font-size: 21rpx;
}

.system-tag,
.inactive-tag {
  padding: 7rpx 14rpx;
  border-radius: 8rpx;
  font-size: 21rpx;
}

.system-tag {
  background: #f0f3ef;
  color: #89928b;
}

.inactive-tag {
  background: #f4eeee;
  color: #a47772;
}

.empty-section {
  padding: 46rpx 20rpx;
  border: 1px solid #e4ebe1;
  border-radius: 18rpx;
  background: #ffffff;
  color: #9aa19c;
  text-align: center;
  font-size: 24rpx;
}

.state {
  padding: 90rpx 20rpx;
  color: #89928b;
  text-align: center;
  font-size: 25rpx;
}

.retry-button {
  margin-top: 28rpx;
  border: 1px solid #d5e1d2;
  border-radius: 14rpx;
  background: #ffffff;
  color: #52775a;
  font-size: 25rpx;
  line-height: 72rpx;
}

.retry-button::after {
  border: none;
}
.editable-row:active {
  background: #f7f9f6;
}

.row-action {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.category-arrow {
  color: #a8b0aa;
  font-size: 40rpx;
}
</style>
