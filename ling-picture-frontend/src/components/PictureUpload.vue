<template>
  <div class="picture-upload">
    <div v-if="props.picture?.url" class="picture-preview">
      <img :src="props.picture.url" alt="picture" />
      <div class="reupload-button-container">
        <a-button type="link" @click="handleReupload">重新上传</a-button>
        <a-button type="link" @click="handleEdit">编辑图片</a-button>
        <a-button type="primary" ghost :icon="h(FullscreenOutlined)" @click="handleOutPainting">AI 扩图</a-button>
      </div>
    </div>
    <div v-if="props.picture" style="margin-top: 8px; font-size: 12px; color: #666;">
      图片ID: {{ props.picture.id }}, 图片URL: {{ props.picture.url }}
    </div>
    <a-upload v-else list-type="picture-card" :show-upload-list="false" :custom-request="handleUpload"
      :before-upload="beforeUpload">
      <div>
        <loading-outlined v-if="loading"></loading-outlined>
        <plus-outlined v-else></plus-outlined>
        <div class="ant-upload-text">点击或拖拽上传图片</div>
      </div>
    </a-upload>
    <image-cropper
      :visible="cropperVisible"
      @update:visible="(value) => cropperVisible = value"
      :image-url="props.picture?.url || ''"
      :picture-id="props.picture?.id"
      :space-id="props.spaceId"
      @success="handleEditSuccess"
      @cancel="handleEditCancel"
    />
    <image-out-painting
      ref="outPaintingRef"
      :picture="props.picture"
      :space-id="props.spaceId"
      @success="handleEditSuccess"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, h } from 'vue'
import { message } from 'ant-design-vue'
import { LoadingOutlined, PlusOutlined, FullscreenOutlined } from '@ant-design/icons-vue'
import myAxios from '@/request'
import ImageCropper from './ImageCropper.vue'
import ImageOutPainting from './ImageOutPainting.vue'

interface Props {
  picture?: API.PictureVO
  onSuccess?: (newPicture: API.PictureVO) => void
  spaceId?: number | string
}

const props = defineProps<Props>()

const loading = ref(false)
const cropperVisible = ref(false)
const outPaintingRef = ref<any>(null)

// 处理编辑图片
const handleEdit = () => {
  cropperVisible.value = true
}

// 处理AI扩图
const handleOutPainting = () => {
  if (outPaintingRef.value) {
    outPaintingRef.value.openModal()
  }
}

// 处理编辑成功
const handleEditSuccess = (newPicture: API.PictureVO) => {
  props.onSuccess?.(newPicture)
}

// 处理编辑取消
const handleEditCancel = () => {
  cropperVisible.value = false
}

/**
 * 上传前校验
 */
const beforeUpload = (file: any) => {
  const isJpgOrPng = file.type === 'image/jpeg' || file.type === 'image/png'
  if (!isJpgOrPng) {
    message.error('不支持上传该格式的图片，推荐 jpg 或 png')
  }
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isLt2M) {
    message.error('不能上传超过 2M 的图片')
  }
  return isJpgOrPng && isLt2M
}

// 修改handleUpload函数
const handleUpload = async ({ file }: any) => {
  loading.value = true
  try {
    // 公共图库允许 spaceId 为空；个人空间则携带 spaceId
    const params: { spaceId?: number | string; id?: number } = {
    }
    if (props.spaceId !== undefined && props.spaceId !== null && props.spaceId !== '') {
      params.spaceId = props.spaceId
    }
    if (props.picture?.id) {
      params.id = props.picture.id
    }

    // 构造 FormData：按后端常见 @RequestPart("pictureUploadRequest") 传 JSON
    const formData = new FormData()
    formData.append('file', file)
    const pictureUploadRequest: API.PictureUploadRequest = {}
    if (props.spaceId !== undefined && props.spaceId !== null && props.spaceId !== '') {
      pictureUploadRequest.spaceId = Number(props.spaceId)
    }
    if (props.picture?.id) {
      pictureUploadRequest.id = props.picture.id
    }
    formData.append(
      'pictureUploadRequest',
      new Blob([JSON.stringify(pictureUploadRequest)], { type: 'application/json' })
    )

    const res = await myAxios.post('/picture/upload', formData, {
      params
    })

    if (res.data.code === 0 && res.data.data) {
      message.success('图片上传成功')
      props.onSuccess?.(res.data.data)
    } else {
      message.error('图片上传失败，' + res.data.message)
    }
  } catch (error) {
    console.error('上传失败:', error)
    message.error('图片上传失败')
  } finally {
    loading.value = false
  }
}

// 重新上传函数
const handleReupload = () => {
  // 触发重新上传，这里可以通过ref获取上传组件并调用点击事件
  // 或者简单地清除当前图片，让用户重新选择
  props.onSuccess?.(undefined as any)
}
</script>

<style scoped>
.picture-upload {
  width: 100%;
  max-width: 400px;
  margin: 0 auto 16px;
  min-height: 200px;
}

.picture-upload .picture-preview {
  width: 100%;
  max-height: 300px;
  border: 2px solid #d9d9d9;
  border-radius: 8px;
  padding: 16px;
  box-sizing: border-box;
  text-align: center;
  background-color: white;
  position: relative;
}

.picture-upload .picture-preview img {
  max-width: 100%;
  max-height: 200px;
  object-fit: contain;
  border-radius: 4px;
}

.picture-upload .reupload-button-container {
  margin-top: 16px;
  text-align: center;
}

.picture-upload .reupload-button-container .ant-btn {
  font-size: 14px;
  padding: 0 16px;
}

.picture-upload :deep(.ant-upload) {
  width: 100% !important;
  min-height: 200px;
  max-height: 400px;
  border: 2px dashed #d9d9d9;
  border-radius: 8px;
  transition: all 0.3s;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.picture-upload :deep(.ant-upload:hover) {
  border-color: #1890ff;
  box-shadow: 0 0 0 2px rgba(24, 144, 255, 0.2);
}

.picture-upload img {
  max-width: 100%;
  max-height: 480px;
  object-fit: contain;
  border-radius: 4px;
}

.picture-upload :deep(.ant-upload-select-picture-card i) {
  font-size: 48px;
  color: #999;
}

.picture-upload :deep(.ant-upload-select-picture-card .ant-upload-text) {
  margin-top: 16px;
  color: #666;
  font-size: 16px;
}

.picture-upload :deep(.ant-upload-list-item) {
  width: 100%;
  height: 100%;
}
</style>