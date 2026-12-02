<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        数据导出
      </text>

      <view class="header-space"></view>
    </view>

    <view class="section">
      <text class="section-title">
        导出范围
      </text>

      <view
        class="option-row"
        @click="exportMode = 'all'"
      >
        <view class="option-content">
          <text class="option-name">
            全部数据
          </text>

          <text class="option-description">
            导出当前账号的所有记账数据
          </text>
        </view>

        <view
          class="radio"
          :class="{ selected: exportMode === 'all' }"
        ></view>
      </view>

      <view class="divider"></view>

      <view
        class="option-row"
        @click="exportMode = 'range'"
      >
        <view class="option-content">
          <text class="option-name">
            按日期导出
          </text>

          <text class="option-description">
            只导出指定时间范围内的数据
          </text>
        </view>

        <view
          class="radio"
          :class="{ selected: exportMode === 'range' }"
        ></view>
      </view>
    </view>

    <view
      v-if="exportMode === 'range'"
      class="section date-section"
    >
      <text class="section-title">
        日期范围
      </text>

      <picker
        mode="date"
        :value="startDate"
        @change="changeStartDate"
      >
        <view class="date-row">
          <text class="date-label">
            开始日期
          </text>

          <view class="date-value">
            <text :class="{ placeholder: !startDate }">
              {{ startDate || '请选择' }}
            </text>

            <text class="arrow">
              ›
            </text>
          </view>
        </view>
      </picker>

      <view class="divider"></view>

      <picker
        mode="date"
        :value="endDate"
        @change="changeEndDate"
      >
        <view class="date-row">
          <text class="date-label">
            结束日期
          </text>

          <view class="date-value">
            <text :class="{ placeholder: !endDate }">
              {{ endDate || '请选择' }}
            </text>

            <text class="arrow">
              ›
            </text>
          </view>
        </view>
      </picker>
    </view>

    <view class="file-info">
      <text class="file-info-title">
        导出内容
      </text>

      <text class="file-info-text">
        账单、预算、存钱目标和存取记录将整理为 CSV 文件，并统一打包为 ZIP 下载。
      </text>
    </view>

    <button
      class="export-button"
      :disabled="exporting"
      @click="confirmExport"
    >
      {{ exporting ? '正在生成...' : '导出数据' }}
    </button>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { BASE_URL } from '../../utils/request.js'

const exportMode = ref('all')
const startDate = ref('')
const endDate = ref('')
const exporting = ref(false)

function changeStartDate(event) {
  startDate.value = event.detail.value
}

function changeEndDate(event) {
  endDate.value = event.detail.value
}

function validateRange() {
  if (exportMode.value === 'all') {
    return ''
  }

  if (!startDate.value) {
    return '请选择开始日期'
  }

  if (!endDate.value) {
    return '请选择结束日期'
  }

  // YYYY-MM-DD 可以直接按字符串比较先后。
  if (startDate.value > endDate.value) {
    return '结束日期不能早于开始日期'
  }

  return ''
}

function confirmExport() {
  const message = validateRange()

  if (message) {
    uni.showToast({
      title: message,
      icon: 'none'
    })
    return
  }

  const rangeText =
    exportMode.value === 'all'
      ? '全部记账数据'
      : `${startDate.value} 至 ${endDate.value} 的数据`

  uni.showModal({
    title: '导出数据',
    content: `确定导出${rangeText}吗？`,
    confirmText: '导出',
    confirmColor: '#52775a',

    success: (result) => {
      if (result.confirm) {
        exportData()
      }
    }
  })
}

function exportData() {
  if (exporting.value) {
    return
  }

  const token = uni.getStorageSync('token')

  let url = `${BASE_URL}/api/exports/accounting`

  if (exportMode.value === 'range') {
    const query =
      `startDate=${encodeURIComponent(startDate.value)}` +
      `&endDate=${encodeURIComponent(endDate.value)}`

    url += `?${query}`
  }

  exporting.value = true

  uni.request({
    url,
    method: 'GET',
    responseType: 'arraybuffer',
    header: {
      Authorization: `Bearer ${token}`
    },

    success: (response) => {
      if (
        response.statusCode < 200 ||
        response.statusCode >= 300
      ) {
        uni.showToast({
          title: '数据导出失败',
          icon: 'none'
        })
        return
      }

      downloadZip(response.data)
    },

    fail: (error) => {
      console.error('数据导出请求失败', error)

      uni.showToast({
        title: '网络异常，导出失败',
        icon: 'none'
      })
    },

    complete: () => {
      exporting.value = false
    }
  })
}

/**
 * 当前项目运行在H5浏览器中，
 * 将后端返回的二进制数据转换成ZIP并触发下载。
 */
function downloadZip(arrayBuffer) {
  // #ifdef H5
  const blob = new Blob(
    [arrayBuffer],
    {
      type: 'application/zip'
    }
  )

  const downloadUrl =
    window.URL.createObjectURL(blob)

  const link =
    document.createElement('a')

  link.href = downloadUrl
  link.download = createFileName()
  link.style.display = 'none'

  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)

  window.setTimeout(() => {
    window.URL.revokeObjectURL(downloadUrl)
  }, 1000)

  uni.showToast({
    title: '导出成功',
    icon: 'success'
  })
  // #endif

  // #ifndef H5
  uni.showToast({
    title: '请在浏览器中导出',
    icon: 'none'
  })
  // #endif
}

function createFileName() {
  const now = new Date()

  const year = now.getFullYear()
  const month = String(
    now.getMonth() + 1
  ).padStart(2, '0')
  const day = String(
    now.getDate()
  ).padStart(2, '0')

  return `xiaoya-export-${year}${month}${day}.zip`
}

function goBack() {
  uni.navigateBack()
}
</script>

<style>
page {
  min-height: 100%;
  background: #f5f7f3;
}

.page {
  min-height: 100vh;
  box-sizing: border-box;
  padding: 36rpx 32rpx;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 42rpx;
}

.back-button,
.header-space {
  width: 64rpx;
  height: 64rpx;
}

.back-button {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #496b51;
  font-size: 52rpx;
  line-height: 64rpx;
}

.page-title {
  color: #344239;
  font-size: 34rpx;
  font-weight: 600;
}

.section {
  overflow: hidden;
  padding: 0 28rpx;
  border: 1px solid #e4ebe1;
  border-radius: 20rpx;
  background: #ffffff;
}

.section-title {
  display: block;
  padding-top: 26rpx;
  color: #7d877f;
  font-size: 23rpx;
}

.option-row,
.date-row {
  display: flex;
  min-height: 106rpx;
  align-items: center;
  justify-content: space-between;
}

.option-content {
  display: flex;
  flex-direction: column;
}

.option-name,
.date-label {
  color: #344239;
  font-size: 28rpx;
}

.option-description {
  margin-top: 7rpx;
  color: #9aa19c;
  font-size: 22rpx;
}

.radio {
  width: 32rpx;
  height: 32rpx;
  box-sizing: border-box;
  border: 2rpx solid #b8c2b9;
  border-radius: 50%;
}

.radio.selected {
  border: 9rpx solid #668d6b;
}

.divider {
  height: 1px;
  background: #edf1eb;
}

.date-section {
  margin-top: 24rpx;
}

.date-value {
  display: flex;
  align-items: center;
  color: #536459;
  font-size: 26rpx;
}

.placeholder {
  color: #a0a8a2;
}

.arrow {
  margin-left: 16rpx;
  color: #a8b0aa;
  font-size: 40rpx;
}

.file-info {
  margin-top: 28rpx;
  padding: 0 8rpx;
}

.file-info-title {
  display: block;
  color: #667069;
  font-size: 24rpx;
}

.file-info-text {
  display: block;
  margin-top: 10rpx;
  color: #929a94;
  font-size: 22rpx;
  line-height: 36rpx;
}

.export-button {
  margin-top: 44rpx;
  border: none;
  border-radius: 16rpx;
  background: #668d6b;
  color: #ffffff;
  font-size: 28rpx;
  line-height: 86rpx;
}

.export-button::after {
  border: none;
}

.export-button[disabled] {
  background: #aebfaf;
  color: #ffffff;
}
</style>
