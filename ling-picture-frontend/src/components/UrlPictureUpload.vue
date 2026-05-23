<template>
  <div class="url-picture-upload">
    <div class="upload-container">
      <a-input v-model:value="fileUrl" style="flex: 1; margin-right: 8px" placeholder="请输入图片 URL" />
      <a-button type="primary" :loading="loading" @click="handleUpload" style="width: 100px">提交</a-button>
    </div>
    <img v-if="props.picture?.url" :src="props.picture.url" alt="avatar"
      style="max-width: 100%; max-height: 300px; object-fit: contain; border-radius: 4px;" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { message } from 'ant-design-vue'
import { uploadPictureByUrl } from '@/API/tupianguanli'

interface Props {
  picture?: API.PictureVO
  onSuccess?: (newPicture: API.PictureVO) => void
  spaceId?: number | string
}

const props = defineProps<Props>()

const loading = ref(false)
const fileUrl = ref('')

/**
 * 上传
 */
const handleUpload = async () => {
  if (!fileUrl.value) {
    message.error('请输入图片 URL')
    return
  }

  loading.value = true
  try {
    const params: API.PictureUploadRequest = {
      fileUrl: fileUrl.value,
      spaceId: props.spaceId
    }
    if (props.picture) {
      params.id = props.picture.id
    }
    const res = await uploadPictureByUrl(params)
    if (res.data.code === 0 && res.data.data) {
      message.success('图片上传成功')
      // 将上传成功的图片信息传递给父组件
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
</script>

<style scoped>
.url-picture-upload {
  width: 100%;
  max-width: 600px;
  margin: 0 auto 16px;
  min-height: 200px;
  padding: 20px;
  border: 2px dashed #d9d9d9;
  border-radius: 8px;
  background-color: #fafafa;
  transition: all 0.3s;
}

.url-picture-upload:hover {
  border-color: #1890ff;
  box-shadow: 0 0 0 2px rgba(24, 144, 255, 0.2);
}

.upload-container {
  display: flex;
  align-items: center;
  width: 100%;
  margin-bottom: 16px;
}

.url-picture-upload img {
  margin-top: 16px;
  border: 1px solid #d9d9d9;
  padding: 8px;
  background-color: white;
  width: 100%;
}
</style>