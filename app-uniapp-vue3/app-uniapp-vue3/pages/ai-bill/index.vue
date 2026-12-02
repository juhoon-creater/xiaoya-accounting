<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        智能记账
      </text>

      <view class="header-space"></view>
    </view>

    <view class="input-section">
      <text class="section-label">
        描述这笔账
      </text>

      <textarea
        v-model="inputText"
        class="bill-input"
        maxlength="1000"
        placeholder="例如：昨天晚饭花了68元，心情不错"
      />

      <picker
        mode="date"
        :value="referenceDate"
        @change="onReferenceDateChange"
      >
        <view class="date-row">
          <text>日期基准</text>

          <text class="date-value">
            {{ referenceDate }}　›
          </text>
        </view>
      </picker>

      <text class="form-tip">
        日期基准用于理解“今天”“昨天”等说法
      </text>
	  <view class="upload-actions">
	    <button
	      :class="['upload-button', 'voice-button', { recording }]"
	      :disabled="generating || uploading"
	      @click="toggleRecording"
	    >
	      <text class="voice-dot"></text>
	      <text>{{ voiceButtonText }}</text>
	    </button>

	    <button
	      class="upload-button"
	      :disabled="generating || uploading || recording"
	      @click="chooseReceipt"
	    >
	      {{
	        uploading && uploadKind === 'receipt'
	          ? '正在识别...'
	          : '上传小票'
	      }}
	    </button>
	  </view>

	  <text class="upload-tip">
	    点击开始说话，再次点击结束并自动识别；最长录制60秒
	  </text>
    </view>

    <button
      class="generate-button"
      :disabled="generating || uploading || recording"
      @click="generateDraft"
    >
      {{ generating ? '正在识别...' : '生成账单草稿' }}
    </button>

    <view v-if="draft" class="draft-section">
      <view class="draft-header">
        <text class="draft-title">
          识别结果
        </text>

        <text
          class="confidence"
          :class="{ warning: confidenceValue < 0.7 }"
        >
          置信度 {{ confidencePercent }}%
        </text>
      </view>

      <view
        v-if="needsReview"
        class="review-tip"
      >
        部分信息可能不准确，请在保存前仔细检查。
      </view>

      <view class="draft-row">
        <text class="draft-label">类型</text>
        <text class="draft-value">
          {{ typeText }}
        </text>
      </view>

      <view class="draft-row">
        <text class="draft-label">金额</text>
        <text class="draft-value">
          {{ draft.amount ? `¥${draft.amount}` : '未识别' }}
        </text>
      </view>

      <view class="draft-row">
        <text class="draft-label">分类</text>
        <text class="draft-value">
          {{ draft.categoryName || '未识别' }}
        </text>
      </view>

      <view class="draft-row">
        <text class="draft-label">日期</text>
        <text class="draft-value">
          {{ draft.transactionDate || '未识别' }}
        </text>
      </view>

      <view class="draft-row">
        <text class="draft-label">备注</text>
        <text class="draft-value">
          {{ draft.remark || '无' }}
        </text>
      </view>

      <view class="draft-row">
        <text class="draft-label">心情</text>
        <text class="draft-value">
          {{ draft.mood || '未识别' }}
        </text>
      </view>

      <view
        v-if="draft.warnings && draft.warnings.length"
        class="warning-list"
      >
        <text
          v-for="(item, index) in draft.warnings"
          :key="index"
          class="warning-item"
        >
          {{ item }}
        </text>
      </view>

      <button
        class="confirm-button"
        @click="openConfirmPage"
      >
        检查并保存
      </button>
    </view>
  </view>
</template>

<script setup>
import {
  computed,
  onBeforeUnmount,
  ref
} from 'vue'
import {
  BASE_URL,
  request
} from '../../utils/request.js'

function getToday() {
  const now = new Date()
  const month = String(
    now.getMonth() + 1
  ).padStart(2, '0')
  const day = String(
    now.getDate()
  ).padStart(2, '0')

  return `${now.getFullYear()}-${month}-${day}`
}

const inputText = ref('')
const referenceDate = ref(getToday())
const generating = ref(false)
const draft = ref(null)
const uploading = ref(false)
const uploadKind = ref('')
const recording = ref(false)
const recordingSeconds = ref(0)

let microphoneStream = null
let audioContext = null
let audioSource = null
let audioProcessor = null
let recordedBuffers = []
let recordingTimer = null

const confidenceValue = computed(() => {
  return Number(draft.value?.confidence || 0)
})

const confidencePercent = computed(() => {
  return Math.round(confidenceValue.value * 100)
})

const typeText = computed(() => {
  if (draft.value?.transactionType === 'EXPENSE') {
    return '支出'
  }

  if (draft.value?.transactionType === 'INCOME') {
    return '收入'
  }

  return '未识别'
})

const needsReview = computed(() => {
  if (!draft.value) {
    return false
  }

  return (
    confidenceValue.value < 0.7 ||
    (draft.value.missingFields || []).length > 0 ||
    (draft.value.warnings || []).length > 0
  )
})

const voiceButtonText = computed(() => {
  if (uploading.value && uploadKind.value === 'voice') {
    return '正在识别...'
  }

  if (recording.value) {
    return `结束录音 ${formatRecordingTime(recordingSeconds.value)}`
  }

  return '开始说话'
})

function onReferenceDateChange(event) {
  referenceDate.value = event.detail.value
}

async function generateDraft() {
  const text = inputText.value.trim()

  if (!text) {
    uni.showToast({
      title: '请先描述这笔账',
      icon: 'none'
    })
    return
  }

  if (generating.value) {
    return
  }

  generating.value = true
  draft.value = null

  try {
    const response = await request({
      url: '/api/ai/bill-drafts/text',
      method: 'POST',
      data: {
        text,
        referenceDate: referenceDate.value
      }
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '账单识别失败'
      )
    }

    draft.value = response.data
  } catch (error) {
    const message =
      (error && (error.msg || error.message)) ||
      '账单识别失败，请重试'

    uni.showToast({
      title: message,
      icon: 'none'
    })
  } finally {
    generating.value = false
  }
}
/**
 * 开始或结束一次直接语音输入。
 */
function toggleRecording() {
  if (recording.value) {
    finishRecording()
    return
  }

  startRecording()
}

/**
 * 从浏览器麦克风取得声音，并把单声道PCM采样保存在内存中。
 */
async function startRecording() {
  if (generating.value || uploading.value) {
    return
  }

  if (
    typeof navigator === 'undefined' ||
    !navigator.mediaDevices?.getUserMedia
  ) {
    showToast('当前浏览器不支持直接录音')
    return
  }

  if (
    typeof window !== 'undefined' &&
    !window.isSecureContext &&
    window.location.hostname !== 'localhost'
  ) {
    showToast('麦克风需要HTTPS环境')
    return
  }

  try {
    microphoneStream =
      await navigator.mediaDevices.getUserMedia({
        audio: {
          channelCount: 1,
          echoCancellation: true,
          noiseSuppression: true
        }
      })

    const AudioContextClass =
      window.AudioContext || window.webkitAudioContext

    if (!AudioContextClass) {
      throw new Error('当前浏览器不支持录音')
    }

    audioContext = new AudioContextClass()

    if (audioContext.state === 'suspended') {
      await audioContext.resume()
    }

    audioSource =
      audioContext.createMediaStreamSource(
        microphoneStream
      )
    audioProcessor =
      audioContext.createScriptProcessor(4096, 1, 1)
    recordedBuffers = []

    audioProcessor.onaudioprocess = (event) => {
      if (!recording.value) {
        return
      }

      const channelData =
        event.inputBuffer.getChannelData(0)

      recordedBuffers.push(
        new Float32Array(channelData)
      )
    }

    audioSource.connect(audioProcessor)
    audioProcessor.connect(audioContext.destination)

    recordingSeconds.value = 0
    recording.value = true
    recordingTimer = setInterval(() => {
      recordingSeconds.value += 1

      if (recordingSeconds.value >= 60) {
        finishRecording()
      }
    }, 1000)
  } catch (error) {
    releaseRecorder()

    if (
      error?.name === 'NotAllowedError' ||
      error?.name === 'PermissionDeniedError'
    ) {
      showToast('请允许浏览器使用麦克风')
      return
    }

    console.error('启动麦克风失败', error)
    showToast(error?.message || '无法启动麦克风')
  }
}

/**
 * 结束录音，编码为后端已支持的WAV并立即上传识别。
 */
async function finishRecording() {
  if (!recording.value || !audioContext) {
    return
  }

  const sampleRate = audioContext.sampleRate
  recording.value = false

  if (recordingTimer) {
    clearInterval(recordingTimer)
    recordingTimer = null
  }

  const buffers = recordedBuffers
  releaseRecorder()

  if (recordingSeconds.value < 1 || buffers.length === 0) {
    showToast('录音时间太短，请重新说一次')
    return
  }

  const wavBlob = createWavBlob(buffers, sampleRate)

  if (wavBlob.size > 10 * 1024 * 1024) {
    showToast('录音文件不能超过10MB')
    return
  }

  await uploadRecordedVoice(wavBlob)
}

/**
 * 释放麦克风、音频节点和计时器。
 */
function releaseRecorder() {
  recording.value = false

  if (recordingTimer) {
    clearInterval(recordingTimer)
    recordingTimer = null
  }

  if (audioProcessor) {
    audioProcessor.onaudioprocess = null
    audioProcessor.disconnect()
  }

  if (audioSource) {
    audioSource.disconnect()
  }

  if (microphoneStream) {
    microphoneStream
      .getTracks()
      .forEach((track) => track.stop())
  }

  if (audioContext) {
    audioContext.close().catch(() => {})
  }

  microphoneStream = null
  audioContext = null
  audioSource = null
  audioProcessor = null
  recordedBuffers = []
}

/**
 * 将浏览器采集的Float32 PCM编码为单声道16位WAV。
 */
function createWavBlob(buffers, sampleRate) {
  const totalLength = buffers.reduce(
    (total, buffer) => total + buffer.length,
    0
  )
  const wavBuffer = new ArrayBuffer(44 + totalLength * 2)
  const view = new DataView(wavBuffer)

  writeWavText(view, 0, 'RIFF')
  view.setUint32(4, 36 + totalLength * 2, true)
  writeWavText(view, 8, 'WAVE')
  writeWavText(view, 12, 'fmt ')
  view.setUint32(16, 16, true)
  view.setUint16(20, 1, true)
  view.setUint16(22, 1, true)
  view.setUint32(24, sampleRate, true)
  view.setUint32(28, sampleRate * 2, true)
  view.setUint16(32, 2, true)
  view.setUint16(34, 16, true)
  writeWavText(view, 36, 'data')
  view.setUint32(40, totalLength * 2, true)

  let offset = 44

  buffers.forEach((buffer) => {
    for (let index = 0; index < buffer.length; index += 1) {
      const sample = Math.max(-1, Math.min(1, buffer[index]))
      view.setInt16(
        offset,
        sample < 0 ? sample * 0x8000 : sample * 0x7fff,
        true
      )
      offset += 2
    }
  })

  return new Blob([wavBuffer], { type: 'audio/wav' })
}

function writeWavText(view, offset, text) {
  for (let index = 0; index < text.length; index += 1) {
    view.setUint8(offset + index, text.charCodeAt(index))
  }
}

function formatRecordingTime(seconds) {
  return `00:${String(seconds).padStart(2, '0')}`
}

/**
 * 使用FormData直接上传浏览器内存中的WAV录音。
 */
async function uploadRecordedVoice(wavBlob) {
  const token = uni.getStorageSync('token')

  if (!token) {
    showToast('请重新登录后再试')
    return
  }

  uploading.value = true
  uploadKind.value = 'voice'
  draft.value = null

  try {
    const formData = new FormData()
    formData.append(
      'file',
      wavBlob,
      `xiaoya-voice-${Date.now()}.wav`
    )
    formData.append('referenceDate', referenceDate.value)

    const response = await fetch(
      `${BASE_URL}/api/ai/bill-drafts/voice`,
      {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`
        },
        body: formData
      }
    )

    const responseBody = await response.json()

    if (
      !response.ok ||
      responseBody?.code !== 1 ||
      !responseBody?.data
    ) {
      throw new Error(
        responseBody?.msg ||
        responseBody?.message ||
        '语音识别失败'
      )
    }

    draft.value = responseBody.data

    if (responseBody.data.recognizedText) {
      inputText.value = responseBody.data.recognizedText
    }

    uni.showToast({
      title: '语音识别完成',
      icon: 'success'
    })
  } catch (error) {
    console.error('录音上传失败', error)
    showToast(error?.message || '语音识别失败')
  } finally {
    uploading.value = false
    uploadKind.value = ''
    recordingSeconds.value = 0
  }
}
/**
 * 从相册或相机选择小票图片。
 * 后端使用OCR识别商家、金额和消费日期。
 */
function chooseReceipt() {
  if (generating.value || uploading.value) {
    return
  }

  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],

    success: (result) => {
      const filePath = result.tempFilePaths?.[0]
      const fileSize =
        Number(result.tempFiles?.[0]?.size || 0)

      if (!filePath) {
        showToast('没有取得小票图片')
        return
      }

      if (fileSize > 10 * 1024 * 1024) {
        showToast('小票图片不能超过10MB')
        return
      }

      uploadDraftFile({
        filePath,
        kind: 'receipt',
        url: '/api/ai/bill-drafts/receipt',
        formData: {}
      })
    },

    fail: (error) => {
      if (isCancelError(error)) {
        return
      }

      showToast('选择小票失败')
    }
  })
}
/**
 * 语音和小票都使用multipart/form-data上传。
 *
 * uni.uploadFile会自动生成正确的Content-Type和boundary，
 * 不要手动设置Content-Type。
 */
function uploadDraftFile({
  filePath,
  kind,
  url,
  formData
}) {
  const token = uni.getStorageSync('token')

  if (!token) {
    showToast('请重新登录后再试')
    return
  }

  uploading.value = true
  uploadKind.value = kind
  draft.value = null

  uni.uploadFile({
    url: `${BASE_URL}${url}`,
    filePath,
    name: 'file',
    formData,
    header: {
      Authorization: `Bearer ${token}`
    },

    success: (uploadResponse) => {
      const responseBody =
        parseUploadResponse(uploadResponse.data)

      if (
        uploadResponse.statusCode < 200 ||
        uploadResponse.statusCode >= 300 ||
        responseBody?.code !== 1 ||
        !responseBody?.data
      ) {
        showToast(
          responseBody?.msg ||
          responseBody?.message ||
          '文件识别失败'
        )
        return
      }

      draft.value = responseBody.data

      // 把识别出的文字显示在输入框中，
      // 方便用户知道语音或小票识别出了什么。
      if (responseBody.data.recognizedText) {
        inputText.value =
          responseBody.data.recognizedText
      }

      uni.showToast({
        title:
          kind === 'voice'
            ? '语音识别完成'
            : '小票识别完成',
        icon: 'success'
      })
    },

    fail: (error) => {
      console.error('智能记账文件上传失败', error)
      showToast('网络异常，识别失败')
    },

    complete: () => {
      uploading.value = false
      uploadKind.value = ''
    }
  })
}

function parseUploadResponse(data) {
  if (typeof data !== 'string') {
    return data
  }

  try {
    return JSON.parse(data)
  } catch (error) {
    return null
  }
}

function showToast(message) {
  uni.showToast({
    title: message,
    icon: 'none'
  })
}

function isCancelError(error) {
  return Boolean(
    error?.errMsg &&
    error.errMsg.toLowerCase().includes('cancel')
  )
}
function openConfirmPage() {
  if (!draft.value) {
    return
  }

  // 临时保存草稿，确认页读取后再由用户修改。
  uni.setStorageSync(
    'xiaoyaAiBillDraft',
    draft.value
  )

  uni.navigateTo({
    url: '/pages/bills/create?draft=ai'
  })
}

function goBack() {
  uni.navigateBack()
}

onBeforeUnmount(() => {
  releaseRecorder()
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
  margin-bottom: 40rpx;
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
}

.page-title {
  color: #344239;
  font-size: 34rpx;
  font-weight: 600;
}

.input-section,
.draft-section {
  padding: 28rpx;
  border: 1px solid #e1e8df;
  border-radius: 16rpx;
  background: #ffffff;
}

.section-label {
  display: block;
  margin-bottom: 16rpx;
  color: #344239;
  font-size: 27rpx;
}

.bill-input {
  width: 100%;
  min-height: 190rpx;
  box-sizing: border-box;
  padding: 20rpx;
  border: 1px solid #dce4da;
  border-radius: 12rpx;
  background: #fafcf9;
  color: #344239;
  font-size: 27rpx;
  line-height: 1.6;
}

.date-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 22rpx;
  padding: 20rpx 0;
  border-top: 1px solid #edf1eb;
  color: #4a584e;
  font-size: 25rpx;
}

.date-value {
  color: #68806d;
}

.form-tip {
  display: block;
  color: #929a94;
  font-size: 21rpx;
}

.generate-button,
.confirm-button {
  border: none;
  border-radius: 14rpx;
  background: #668d6b;
  color: #ffffff;
  font-size: 28rpx;
  line-height: 86rpx;
}

.generate-button {
  margin-top: 26rpx;
}

.generate-button::after,
.confirm-button::after {
  border: none;
}

.generate-button[disabled] {
  background: #aebfaf;
  color: #ffffff;
}

.draft-section {
  margin-top: 28rpx;
}

.draft-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.draft-title {
  color: #344239;
  font-size: 29rpx;
  font-weight: 600;
}

.confidence {
  color: #5d7d63;
  font-size: 23rpx;
}

.confidence.warning {
  color: #ae6b45;
}

.review-tip {
  margin-bottom: 18rpx;
  padding: 16rpx 18rpx;
  border-radius: 10rpx;
  background: #fff6e9;
  color: #9b693f;
  font-size: 22rpx;
  line-height: 34rpx;
}

.draft-row {
  display: flex;
  min-height: 72rpx;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #edf1eb;
}

.draft-label {
  color: #858e87;
  font-size: 24rpx;
}

.draft-value {
  max-width: 70%;
  color: #344239;
  text-align: right;
  font-size: 25rpx;
}

.warning-list {
  margin-top: 18rpx;
}

.warning-item {
  display: block;
  margin-top: 8rpx;
  color: #a36d45;
  font-size: 22rpx;
}

.confirm-button {
  margin-top: 28rpx;
}
.upload-actions {
  display: flex;
  gap: 14rpx;
  margin-top: 24rpx;
}

.upload-button {
  margin: 0;
  flex: 1;
  border: 1px solid #cadbc7;
  border-radius: 12rpx;
  background: #f3f8f1;
  color: #496c50;
  font-size: 25rpx;
  line-height: 76rpx;
}

.upload-button::after {
  border: none;
}

.upload-button[disabled] {
  opacity: 0.6;
}

.voice-button {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12rpx;
}

.voice-dot {
  width: 14rpx;
  height: 14rpx;
  flex-shrink: 0;
  border-radius: 50%;
  background: #82a96f;
}

.voice-button.recording {
  border-color: #d6a69d !important;
  background: #f4ddd6 !important;
  color: #79574f !important;
}

.voice-button.recording .voice-dot {
  background: #b66f64;
  animation: recording-pulse 1.1s ease-in-out infinite;
}

.upload-tip {
  display: block;
  margin-top: 14rpx;
  color: #929a94;
  font-size: 20rpx;
  line-height: 32rpx;
}

@keyframes recording-pulse {
  0%,
  100% {
    opacity: 0.45;
    transform: scale(0.8);
  }

  50% {
    opacity: 1;
    transform: scale(1.18);
  }
}
</style>
