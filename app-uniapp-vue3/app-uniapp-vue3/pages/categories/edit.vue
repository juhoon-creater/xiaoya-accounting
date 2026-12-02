<template>
  <view class="page">
    <view class="page-header">
      <view class="back-button" @click="goBack">
        ‹
      </view>

      <text class="page-title">
        编辑分类
      </text>

      <view class="header-space"></view>
    </view>

    <view v-if="loading" class="state">
      正在加载分类...
    </view>

    <view v-else-if="errorText" class="state">
      <text>{{ errorText }}</text>

      <button
        class="retry-button"
        @click="loadCategory"
      >
        重新加载
      </button>
    </view>

    <template v-else>
      <view class="form-section">
        <view class="form-item">
          <text class="form-label">
            分类名称
          </text>

          <input
            v-model="name"
            class="form-input"
            type="text"
            maxlength="40"
            placeholder="请输入分类名称"
          />
        </view>

        <view class="divider"></view>

        <view class="form-item">
          <text class="form-label">
            收支类型
          </text>

          <view class="type-options">
            <view
              class="type-option"
              :class="{ selected: type === 'EXPENSE' }"
              @click="type = 'EXPENSE'"
            >
              支出
            </view>

            <view
              class="type-option"
              :class="{ selected: type === 'INCOME' }"
              @click="type = 'INCOME'"
            >
              收入
            </view>
          </view>

          <text class="form-tip">
            已被账单使用的分类不能修改收支类型
          </text>
        </view>

        <view class="divider"></view>

        <view class="form-item">
          <text class="form-label">
            排序
          </text>

          <input
            v-model="sortOrder"
            class="form-input"
            type="number"
            maxlength="4"
            placeholder="请输入0至9999"
          />

          <text class="form-tip">
            数字越小，分类显示得越靠前
          </text>
        </view>
      </view>

      <button
        class="save-button"
        :disabled="submitting"
        @click="saveCategory"
      >
        {{ submitting ? '正在保存...' : '保存修改' }}
      </button>

      <button
        v-if="active"
        class="status-button deactivate-button"
        :disabled="submitting"
        @click="confirmDeactivate"
      >
        停用分类
      </button>

      <button
        v-else
        class="status-button activate-button"
        :disabled="submitting"
        @click="activateCategory"
      >
        重新启用
      </button>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request.js'

const categoryId = ref(null)
const name = ref('')
const type = ref('EXPENSE')
const sortOrder = ref('0')
const active = ref(true)

const loading = ref(false)
const submitting = ref(false)
const errorText = ref('')

async function loadCategory() {
  if (!categoryId.value) {
    errorText.value = '分类编号无效'
    return
  }

  loading.value = true
  errorText.value = ''

  try {
    /*
     * 当前后端没有单独的分类详情接口，
     * 因此查询当前用户的全部分类，再按ID找到这一项。
     */
    const response = await request({
      url: '/api/categories?includeInactive=true',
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

    const category = response.data.find(
      item =>
        Number(item.id) === Number(categoryId.value) &&
        !item.system
    )

    if (!category) {
      throw new Error('分类不存在或无权操作')
    }

    name.value = category.name
    type.value = category.type
    sortOrder.value = String(category.sortOrder)
    active.value = category.active
  } catch (error) {
    errorText.value =
      (error && (error.msg || error.message)) ||
      '分类加载失败，请重试'
  } finally {
    loading.value = false
  }
}

function validateForm() {
  const categoryName = name.value.trim()

  if (!categoryName) {
    return '请输入分类名称'
  }

  if (categoryName.length > 40) {
    return '分类名称不能超过40个字符'
  }

  if (
    sortOrder.value === '' ||
    !/^\d+$/.test(String(sortOrder.value))
  ) {
    return '排序必须是0至9999的整数'
  }

  const order = Number(sortOrder.value)

  if (order < 0 || order > 9999) {
    return '排序必须是0至9999的整数'
  }

  return ''
}

async function saveCategory() {
  const validationMessage = validateForm()

  if (validationMessage) {
    uni.showToast({
      title: validationMessage,
      icon: 'none'
    })
    return
  }

  await updateCategory(active.value, '保存成功')
}

/**
 * PUT接口要求一次提交完整分类信息，
 * 因此名称、类型、排序和启用状态都必须发送。
 */
async function updateCategory(
  nextActive,
  successMessage
) {
  if (submitting.value) {
    return
  }

  submitting.value = true

  try {
    const response = await request({
      url: `/api/categories/${categoryId.value}`,
      method: 'PUT',
      data: {
        name: name.value.trim(),
        type: type.value,
        sortOrder: Number(sortOrder.value),
        active: nextActive
      }
    })

    if (response.code !== 1 || !response.data) {
      throw new Error(
        response.msg || '分类修改失败'
      )
    }

    active.value = response.data.active
    name.value = response.data.name
    type.value = response.data.type
    sortOrder.value = String(
      response.data.sortOrder
    )

    uni.showToast({
      title: successMessage,
      icon: 'success'
    })

    setTimeout(() => {
      uni.navigateBack()
    }, 800)
  } catch (error) {
    showError(error, '分类修改失败，请重试')
  } finally {
    submitting.value = false
  }
}

function confirmDeactivate() {
  uni.showModal({
    title: '停用分类',
    content:
      '停用后，该分类不会出现在新增账单的分类列表中，历史账单不会受到影响。',
    confirmText: '停用',
    confirmColor: '#b45c54',

    success: (result) => {
      if (result.confirm) {
        deactivateCategory()
      }
    }
  })
}

/**
 * DELETE在这里表示逻辑停用，不会物理删除分类。
 */
async function deactivateCategory() {
  if (submitting.value) {
    return
  }

  submitting.value = true

  try {
    const response = await request({
      url: `/api/categories/${categoryId.value}`,
      method: 'DELETE'
    })

    if (response.code !== 1) {
      throw new Error(
        response.msg || '分类停用失败'
      )
    }

    active.value = false

    uni.showToast({
      title: '已停用',
      icon: 'success'
    })

    setTimeout(() => {
      uni.navigateBack()
    }, 800)
  } catch (error) {
    showError(error, '分类停用失败，请重试')
  } finally {
    submitting.value = false
  }
}

function activateCategory() {
  const validationMessage = validateForm()

  if (validationMessage) {
    uni.showToast({
      title: validationMessage,
      icon: 'none'
    })
    return
  }

  updateCategory(true, '已重新启用')
}

function showError(error, defaultMessage) {
  const message =
    (error && (error.msg || error.message)) ||
    defaultMessage

  uni.showToast({
    title: message,
    icon: 'none'
  })
}

function goBack() {
  uni.navigateBack()
}

onLoad((options) => {
  const id = Number(options.id)

  if (!Number.isInteger(id) || id <= 0) {
    errorText.value = '分类编号无效'
    return
  }

  categoryId.value = id
  loadCategory()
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
}

.page-title {
  color: #344239;
  font-size: 34rpx;
  font-weight: 600;
}

.form-section {
  overflow: hidden;
  padding: 0 28rpx;
  border: 1px solid #e4ebe1;
  border-radius: 18rpx;
  background: #ffffff;
}

.form-item {
  padding: 28rpx 0;
}

.form-label {
  display: block;
  margin-bottom: 18rpx;
  color: #3c4940;
  font-size: 27rpx;
}

.form-input {
  height: 78rpx;
  box-sizing: border-box;
  padding: 0 20rpx;
  border: 1px solid #dfe6dc;
  border-radius: 13rpx;
  background: #fafcf9;
  color: #303d34;
  font-size: 27rpx;
}

.type-options {
  display: flex;
  gap: 18rpx;
}

.type-option {
  padding: 18rpx 0;
  flex: 1;
  border: 1px solid #dfe6dc;
  border-radius: 13rpx;
  color: #7b867e;
  text-align: center;
  font-size: 26rpx;
}

.type-option.selected {
  border-color: #77977b;
  background: #edf4eb;
  color: #416149;
}

.form-tip {
  display: block;
  margin-top: 12rpx;
  color: #929a94;
  font-size: 22rpx;
  line-height: 34rpx;
}

.divider {
  height: 1px;
  background: #edf1eb;
}

.save-button,
.status-button {
  border: none;
  border-radius: 16rpx;
  font-size: 28rpx;
  line-height: 86rpx;
}

.save-button {
  margin-top: 44rpx;
  background: #668d6b;
  color: #ffffff;
}

.status-button {
  margin-top: 20rpx;
  background: #ffffff;
}

.deactivate-button {
  border: 1px solid #eadbd8;
  color: #b45c54;
}

.activate-button {
  border: 1px solid #ccdcca;
  color: #52775a;
}

.save-button::after,
.status-button::after,
.retry-button::after {
  border: none;
}

.save-button[disabled],
.status-button[disabled] {
  opacity: 0.6;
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
</style>
