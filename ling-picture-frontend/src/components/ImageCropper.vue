<template>
  <a-modal :visible="visible" @update:visible="(value) => emit('update:visible', value)" title="编辑图片" width="800px"
    @cancel="handleCancel" :footer="null">
    <div class="image-cropper-container">
      <div v-if="loading" class="loading-container">
        <a-spin tip="加载中..." />
      </div>
      <div v-else-if="error" class="error-container">
        <a-alert type="error" message="图片加载失败" description="请检查网络连接或图片地址" show-icon />
        <a-button type="primary" style="margin-top: 16px" @click="loadImage">重试</a-button>
      </div>
      <div v-else-if="!imageUrl" class="error-container">
        <a-alert type="warning" message="图片地址为空" description="请确保图片已正确上传" show-icon />
      </div>
      <div v-else class="cropper-wrapper">
        <vue-cropper ref="cropper" :img="imageUrl" :outputSize="1" :outputType="'jpeg'" :info="true" :canScale="true"
          :autoCrop="true" :autoCropWidth="300" :autoCropHeight="300" :fixed="false" :fixedNumber="[1, 1]" :full="true"
          :fixedBox="false" :canMove="true" :canMoveBox="true" :original="false" :centerBox="false" :infoTrue="true"
          :maxImgSize="2048" :enlarge="1" :mode="'contain'" @img-load-failed="handleImgLoadFailed" />
      </div>
      <!-- 协同编辑操作 -->
      <div class="image-edit-actions" style="margin-top: 16px" v-if="isTeamSpace">
        <a-space>
          <a-button v-if="editingUser" disabled>{{ editingUser.userName }} 正在编辑</a-button>
          <a-button v-if="canEnterEdit" type="primary" ghost @click="enterEdit">进入编辑</a-button>
          <a-button v-if="canExitEdit" danger ghost @click="exitEdit">退出编辑</a-button>
        </a-space>
      </div>
      <div class="modal-footer" style="margin-top: 24px">
        <a-button @click="rotateLeft" :disabled="!canEdit">向左旋转</a-button>
        <a-button @click="rotateRight" :disabled="!canEdit">向右旋转</a-button>
        <a-button @click="changeScale(1)" :disabled="!canEdit">放大</a-button>
        <a-button @click="changeScale(-1)" :disabled="!canEdit">缩小</a-button>
        <div style="flex: 1"></div>
        <a-button @click="handleCancel">取消</a-button>
        <a-button type="primary" :loading="saving" :disabled="!canEdit" @click="handleSave">确认</a-button>
      </div>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, computed, onUnmounted, watchEffect } from 'vue'
import { message } from 'ant-design-vue'
import { VueCropper } from 'vue-cropper'
import 'vue-cropper/dist/index.css'
import myAxios from '@/request'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import PictureEditWebSocket from '@/utils/pictureEditWebSocket'
import { SPACE_TYPE_ENUM } from '@/constant/space'

interface Props {
  visible: boolean
  imageUrl: string
  pictureId?: number
  spaceId?: number | string
  space?: any
  picture?: any
  onSuccess?: (newPicture: any) => void
  onCancel?: () => void
}

const props = defineProps<Props>()
const emit = defineEmits(['update:visible', 'success', 'cancel'])

const cropper = ref<any>(null)
const loading = ref(false)
const saving = ref(false)
const error = ref(false)
const imageUrl = ref(props.imageUrl)

// 协同编辑相关
const loginUserStore = useLoginUserStore()
const loginUser = loginUserStore.loginUser
const editingUser = ref<any>(undefined)
let websocket: PictureEditWebSocket | null = null

// 是否为团队空间
const isTeamSpace = computed(() => {
  return props.space?.spaceType === SPACE_TYPE_ENUM.TEAM
})

// 当前用户是否可进入编辑
const canEnterEdit = computed(() => {
  return !editingUser.value
})

// 正在编辑的用户是本人，可退出编辑
const canExitEdit = computed(() => {
  return editingUser.value?.id === loginUser.id
})

// 可以点击编辑图片的操作按钮
const canEdit = computed(() => {
  // 不是团队空间，默认就可以编辑
  if (!isTeamSpace.value) {
    return true
  }
  // 团队空间，只有编辑者才能协同编辑
  return editingUser.value?.id === loginUser.id
})

// 检查cropper实例
const checkCropperInstance = () => {
  console.log('检查cropper实例:', cropper.value)
  if (cropper.value) {
    console.log('cropper实例方法:', Object.keys(cropper.value))
  }
}

// 加载图片
const loadImage = () => {
  loading.value = true
  error.value = false
  console.log('开始加载图片:', props.imageUrl)
  console.log('imageUrl ref值:', imageUrl.value)
  // 模拟图片加载
  setTimeout(() => {
    loading.value = false
    console.log('图片加载完成')
  }, 500)
}

// 旋转图片
const rotateLeft = () => {
  if (cropper.value) {
    cropper.value.rotateLeft()
    editAction('rotateLeft')
  }
}

const rotateRight = () => {
  if (cropper.value) {
    cropper.value.rotateRight()
    editAction('rotateRight')
  }
}

// 缩放
const changeScale = (num: number) => {
  console.log('点击缩放按钮，cropper实例:', cropper.value, '缩放值:', num)
  if (cropper.value) {
    cropper.value.changeScale(num)
    console.log('缩放成功')
    editAction(num > 0 ? 'zoomIn' : 'zoomOut')
  } else {
    console.error('cropper实例未获取到')
  }
}

// 处理图片加载失败
const handleImgLoadFailed = () => {
  error.value = true
  loading.value = false
  console.error('图片加载失败:', props.imageUrl)
}

// 处理取消
const handleCancel = () => {
  // 断开 WebSocket 连接
  if (websocket) {
    websocket.disconnect()
  }
  editingUser.value = undefined
  emit('update:visible', false)
  emit('cancel')
  props.onCancel?.()
}

// 初始化 WebSocket 连接，绑定监听事件
const initWebsocket = () => {
  const pictureId = props.picture?.id
  if (!pictureId || !props.visible) {
    return
  }
  // 防止之前的连接未释放
  if (websocket) {
    websocket.disconnect()
  }
  // 创建 websocket 实例
  websocket = new PictureEditWebSocket(pictureId)
  // 建立连接
  websocket.connect()

  // 监听一系列的事件
  websocket.on('open', () => {
    console.log('WebSocket 连接已建立')
    message.info('协同编辑连接已建立')
  })

  websocket.on('close', () => {
    console.log('WebSocket 连接已关闭')
    message.info('协同编辑连接已关闭')
    editingUser.value = undefined
  })

  websocket.on('error', (error) => {
    console.error('WebSocket 错误：', error)
    message.error('协同编辑连接发生错误')
  })

  websocket.on('info', (msg) => {
    console.log('收到通知消息：', msg)
    message.info(msg.message)
  })

  websocket.on('enterEdit', (msg) => {
    console.log('收到进入编辑状态的消息：', msg)
    message.info(msg.message)
    editingUser.value = msg.user
  })

  websocket.on('editAction', (msg) => {
    console.log('收到编辑操作的消息：', msg)
    // 不需要每次都显示消息，避免打扰用户
    // 根据收到的编辑操作，执行相应的操作
    switch (msg.editAction) {
      case 'rotateLeft':
        rotateLeft()
        break
      case 'rotateRight':
        rotateRight()
        break
      case 'zoomIn':
        changeScale(1)
        break
      case 'zoomOut':
        changeScale(-1)
        break
    }
  })

  websocket.on('exitEdit', (msg) => {
    console.log('收到退出编辑状态的消息：', msg)
    message.info(msg.message)
    editingUser.value = undefined
  })
}

// 进入编辑状态
const enterEdit = () => {
  if (websocket) {
    // 发送进入编辑状态的请求
    websocket.sendMessage({
      type: 'enterEdit'
    })
  }
}

// 退出编辑状态
const exitEdit = () => {
  if (websocket) {
    // 发送退出编辑状态的请求
    websocket.sendMessage({
      type: 'exitEdit'
    })
  }
}

// 编辑图片操作
const editAction = (action: string) => {
  if (websocket) {
    // 发送编辑操作的请求
    websocket.sendMessage({
      type: 'editAction',
      editAction: action
    })
  }
}

// 处理保存
const handleSave = async () => {
  if (!cropper.value) return

  saving.value = true
  try {
    // 获取裁剪后的图片
    cropper.value.getCropBlob(async (blob: Blob) => {
      try {
        // 构造 FormData
        const formData = new FormData()
        formData.append('file', blob, 'cropped.jpg')

        const pictureUploadRequest: any = {}
        if (props.spaceId !== undefined && props.spaceId !== null && props.spaceId !== '') {
          pictureUploadRequest.spaceId = Number(props.spaceId)
        }
        if (props.pictureId) {
          pictureUploadRequest.id = props.pictureId
        }

        formData.append(
          'pictureUploadRequest',
          new Blob([JSON.stringify(pictureUploadRequest)], { type: 'application/json' })
        )

        // 构造 params
        const params: { spaceId?: number | string; id?: number } = {}
        if (props.spaceId !== undefined && props.spaceId !== null && props.spaceId !== '') {
          params.spaceId = props.spaceId
        }
        if (props.pictureId) {
          params.id = props.pictureId
        }

        // 上传图片
        const res = await myAxios.post('/picture/upload', formData, {
          params
        })

        if (res.data.code === 0 && res.data.data) {
          message.success('图片编辑成功')
          emit('update:visible', false)
          emit('success', res.data.data)
          props.onSuccess?.(res.data.data)
        } else {
          message.error('图片编辑失败，' + res.data.message)
        }
      } catch (error) {
        console.error('上传失败:', error)
        message.error('图片上传失败，请检查网络连接')
      } finally {
        saving.value = false
      }
    })
  } catch (error) {
    console.error('裁剪失败:', error)
    message.error('图片裁剪失败')
    saving.value = false
  }
}

// 监听图片地址变化
watch(() => props.imageUrl, (newUrl) => {
  imageUrl.value = newUrl
  loadImage()
}, { immediate: true })

onMounted(() => {
  loadImage()
  // 延迟检查cropper实例
  setTimeout(() => {
    checkCropperInstance()
  }, 1000)
})

// 监听属性和 visible 变化，初始化 WebSocket 连接
watchEffect(() => {
  // 只有团队空间，才初始化 WebSocket 连接
  if (isTeamSpace.value && props.visible) {
    initWebsocket()
  } else if (websocket) {
    // 当组件不可见或不是团队空间时，断开 WebSocket 连接
    websocket.disconnect()
    websocket = null
    editingUser.value = undefined
  }
})

// 组件销毁时，断开 WebSocket 连接
onUnmounted(() => {
  // 断开 WebSocket 连接
  if (websocket) {
    websocket.disconnect()
  }
  editingUser.value = undefined
})
</script>

<style scoped>
.image-cropper-container {
  width: 100%;
}

.loading-container,
.error-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 400px;
}

.cropper-wrapper {
  width: 100%;
  height: 400px;
  position: relative;
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  overflow: hidden;
}

:deep(.vue-cropper) {
  width: 100%;
  height: 100%;
  background-color: #f5f5f5;
}

.cropper-buttons {
  display: flex;
  gap: 12px;
  margin-top: 16px;
  justify-content: center;
}

.modal-footer {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
