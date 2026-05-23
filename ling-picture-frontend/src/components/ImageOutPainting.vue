<template>
  <a-modal class="image-out-painting" v-model:visible="visible" title="AI 扩图" :footer="false" @cancel="closeModal">
    <a-row gutter="16">
      <a-col span="12">
        <h4>原始图片</h4>
        <img :src="props.picture?.url" :alt="props.picture?.name" style="max-width: 100%" />
      </a-col>
      <a-col span="12">
        <h4>扩图结果</h4>
        <div v-if="taskId && !resultImageUrl"
          style="display: flex; flex-direction: column; align-items: center; justify-content: center; height: 200px">
          <a-spin tip="正在生成图片，请耐心等待..." size="large" />
          <p style="margin-top: 16px; font-size: 14px; color: #666">扩图中，可能需要几分钟时间...</p>
        </div>
        <img v-else-if="resultImageUrl" :src="resultImageUrl" :alt="props.picture?.name" style="max-width: 100%" />
      </a-col>
    </a-row>
    <div style="margin-bottom: 16px" />
    <a-flex gap="16" justify="center">
      <a-button type="primary" :loading="!!taskId" ghost @click="createTask">生成图片</a-button>
      <a-button type="primary" v-if="resultImageUrl" :loading="uploadLoading" @click="handleUpload">应用结果</a-button>
    </a-flex>
  </a-modal>
</template>

<script setup lang="ts">
import { ref, onUnmounted } from 'vue'
import { message } from 'ant-design-vue'
import { createPictureOutPaintingTask, getPictureOutPaintingTask, uploadPictureByUrl } from '@/API/tupianguanli'

interface Props {
  picture?: API.PictureVO
  spaceId?: number
  onSuccess?: (newPicture: API.PictureVO) => void
}

const props = defineProps<Props>()
const emit = defineEmits<{
  (e: 'success', newPicture: API.PictureVO): void
}>()

const visible = ref(false)
const resultImageUrl = ref<string>('')
let taskId = ref<string>('')
let pollingTimer: NodeJS.Timeout = null
const uploadLoading = ref<boolean>(false)

const openModal = () => {
  visible.value = true
  resultImageUrl.value = ''
  taskId.value = ''
  uploadLoading.value = false
  if (pollingTimer) {
    clearInterval(pollingTimer)
    pollingTimer = null
  }
}

const closeModal = () => {
  visible.value = false
  if (pollingTimer) {
    clearInterval(pollingTimer)
    pollingTimer = null
  }
}

const clearPolling = () => {
  if (pollingTimer) {
    clearInterval(pollingTimer)
    pollingTimer = null
    taskId.value = ''
  }
}

const createTask = async () => {
  if (!props.picture?.id) {
    message.error('请先选择图片')
    return
  }

  try {
    const res = await createPictureOutPaintingTask({
      id: props.picture.id,
      parameters: {
        xScale: 2,
        yScale: 2,
      },
    })

    if (res.data.code === 0 && res.data.data) {
      message.success('创建任务成功，请耐心等待，不要退出界面')
      console.log(res.data.data.output.taskId)
      taskId.value = res.data.data.output.taskId
      startPolling()
    } else {
      message.error('创建任务失败: ' + res.data.message)
    }
  } catch (error) {
    console.error('创建任务失败:', error)
    message.error('创建任务失败')
  }
}

const startPolling = () => {
  if (!taskId.value) return

  pollingTimer = setInterval(async () => {
    try {
      const res = await getPictureOutPaintingTask({
        taskId: taskId.value,
      })

      if (res.data.code === 0 && res.data.data) {
        const taskResult = res.data.data.output
        if (taskResult) {
          if (taskResult.taskStatus === 'SUCCEEDED') {
            message.success('扩图任务成功')
            resultImageUrl.value = taskResult.outputImageUrl
            clearPolling()
          } else if (taskResult.taskStatus === 'FAILED') {
            const errorMessage = res.data.message || '未知错误'
            console.error('扩图任务失败', { taskResult, message: res.data.message })
            message.error('扩图任务失败: ' + errorMessage)
            clearPolling()
          }
        } else {
          console.error('任务结果为空', res.data)
          message.error('获取任务结果失败: ' + (res.data.message || '未知错误'))
          clearPolling()
        }
      } else {
        console.error('API响应错误', res.data)
        message.error('扩图任务失败: ' + (res.data.message || '未知错误'))
        clearPolling()
      }
    } catch (error) {
      console.error('轮询任务状态失败', error)
      message.error('检测任务状态失败，请稍后重试')
      clearPolling()
    }
  }, 3000) // 每隔3秒轮询一次
}

const handleUpload = async () => {
  if (!resultImageUrl.value) {
    message.error('请先生成扩图结果')
    return
  }

  uploadLoading.value = true
  try {
    const params: API.PictureUploadRequest = {
      fileUrl: resultImageUrl.value,
      spaceId: props.spaceId,
    }

    if (props.picture) {
      params.id = props.picture.id
    }

    const res = await uploadPictureByUrl(params)

    if (res.data.code === 0 && res.data.data) {
      message.success('图片上传成功')
      // 将上传成功的图片信息传递给父组件
      props.onSuccess?.(res.data.data)
      emit('success', res.data.data)
      // 关闭弹窗
      closeModal()
    } else {
      message.error('图片上传失败: ' + res.data.message)
    }
  } catch (error) {
    console.error('上传失败:', error)
    message.error('图片上传失败')
  } finally {
    uploadLoading.value = false
  }
}

onUnmounted(() => {
  clearPolling()
})

defineExpose({
  openModal,
  closeModal
})
</script>

<style scoped>
.image-out-painting {
  text-align: center;
}

.image-out-painting h4 {
  margin-bottom: 16px;
  color: #333;
}

.image-out-painting img {
  border-radius: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}
</style>