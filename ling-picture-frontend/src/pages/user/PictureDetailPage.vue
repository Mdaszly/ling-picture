<script setup lang="ts">
import { ref, onMounted, computed, nextTick, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { byId, deletePicture } from '@/API/tupianguanli'
import { message } from 'ant-design-vue'
import { EditOutlined, DeleteOutlined, DownloadOutlined, ShareAltOutlined, TeamOutlined } from '@ant-design/icons-vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { formatSize, downloadImage } from '@/utils/index'
import ShareModal from '@/components/ShareModal.vue'
import PictureEditWebSocket from '@/utils/pictureEditWebSocket'

const router = useRouter()
const loginUserStore = useLoginUserStore()

// 是否具有编辑权限
const canEdit = computed(() => {
  const loginUser = loginUserStore.loginUser;
  // 未登录不可编辑
  if (!loginUser?.id) {
    return false
  }
  // 仅本人或管理员可编辑
  const user = picture.value.user || {}
  return loginUser.id === user.id || loginUser.userRole === 'admin'
})

const route = useRoute()
const picture = ref<API.PictureVO>({})
const loading = ref(true)
const detailReady = ref(false)

// 分享模态框引用
const shareModalRef = ref()
// 分享链接
const shareLink = ref<string>('')

// 协同编辑相关
const isCollaborative = computed(() => route.query?.collaborative === 'true')
const wsClient = ref<PictureEditWebSocket | null>(null)
const onlineUsers = ref<Array<{ id: number, name: string, avatar: string }>>([])
const collaborationStatus = ref<string>('disconnected')



// 获取图片详情
const fetchPictureDetail = async () => {
  loading.value = true
  detailReady.value = false
  try {
    const res = await byId({
      id: route.params.id,
    })
    if (res.data.code === 0 && res.data.data) {
      picture.value = res.data.data
    } else {
      message.error('获取图片详情失败，' + res.data.message)
    }
  } catch (error) {
    console.error('获取图片详情失败:', error)
    message.error('获取图片详情失败，网络错误或服务器无响应')
  } finally {
    loading.value = false
    nextTick(() => {
      detailReady.value = true
    })
  }
}

// 编辑
const doEdit = () => {
  router.push('/add_picture?id=' + picture.value.id)
}

// 删除
const doDelete = async () => {
  const id = picture.value.id
  if (!id) {
    return
  }
  const res = await deletePicture({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
    router.push('/')
  } else {
    message.error('删除失败')
  }
}

// 处理下载
const doDownload = () => {
  downloadImage(picture.value.url, picture.value.name)
}

// 设为空间壁纸（前端本地持久化）
const setAsSpaceWallpaper = () => {
  const spaceId = picture.value.spaceId
  const url = picture.value.url
  if (!spaceId) {
    message.warning('仅支持将个人空间内的图片设为壁纸')
    return
  }
  if (!url) {
    message.error('图片地址为空，无法设置壁纸')
    return
  }
  const wallpaperMapKey = 'space_wallpaper_map_v1'
  const raw = localStorage.getItem(wallpaperMapKey)
  const wallpaperMap = raw ? JSON.parse(raw) : {}
  wallpaperMap[String(spaceId)] = {
    pictureId: picture.value.id,
    url,
    name: picture.value.name || '空间壁纸',
    updatedAt: Date.now(),
  }
  localStorage.setItem(wallpaperMapKey, JSON.stringify(wallpaperMap))
  message.success('已设为空间壁纸，前往“我的空间”查看效果')
}

// 分享
const doShare = () => {
  shareLink.value = `${window.location.protocol}//${window.location.host}/picture/${picture.value.id}`
  if (shareModalRef.value) {
    shareModalRef.value.openModal()
  }
}

// 初始化协同编辑
const initCollaboration = () => {
  if (!isCollaborative.value || !picture.value.id) return

  // 创建WebSocket客户端
  wsClient.value = new PictureEditWebSocket(picture.value.id)

  // 连接WebSocket
  wsClient.value.connect()

  // 监听WebSocket事件
  wsClient.value.on('open', () => {
    collaborationStatus.value = 'connected'
    message.success('协同编辑连接已建立')
  })

  wsClient.value.on('close', () => {
    collaborationStatus.value = 'disconnected'
    onlineUsers.value = []
    message.warning('协同编辑连接已关闭')
  })

  wsClient.value.on('error', (error) => {
    collaborationStatus.value = 'error'
    message.error('协同编辑连接发生错误')
    console.error('WebSocket error:', error)
  })

  wsClient.value.on('userJoin', (data) => {
    onlineUsers.value.push(data.user)
    message.info(`${data.user.name} 加入了编辑`)
  })

  wsClient.value.on('userLeave', (data) => {
    onlineUsers.value = onlineUsers.value.filter(user => user.id !== data.userId)
    message.info(`${data.userName} 离开了编辑`)
  })

  wsClient.value.on('editOperation', (data) => {
    // 处理编辑操作，这里需要根据实际的编辑操作类型进行处理
    console.log('收到编辑操作:', data)
  })
}

// 关闭协同编辑连接
const closeCollaboration = () => {
  if (wsClient.value) {
    wsClient.value.disconnect()
    wsClient.value = null
    onlineUsers.value = []
    collaborationStatus.value = 'disconnected'
  }
}

// 页面加载时请求一次
onMounted(() => {
  fetchPictureDetail()
})

// 监听图片详情加载完成后初始化协同编辑
watch(() => picture.value.id, (newId) => {
  if (newId && isCollaborative.value) {
    initCollaboration()
  }
})

// 页面卸载时关闭WebSocket连接
onUnmounted(() => {
  closeCollaboration()
})
</script>

<template>
  <div class="picture-detail-page" :class="{ 'detail-ready': detailReady }">
    <div class="content-wrapper section-animate delay-1">
      <h2>图片详情</h2>

      <a-spin :spinning="loading">
        <a-row :gutter="[16, 16]">
          <!-- 图片展示区 -->
          <a-col :sm="24" :md="16" :xl="18">
            <a-card title="图片预览" class="preview-card">
              <div class="preview-stage" :class="{ loading }">
                <img class="preview-bg" :src="picture.url" :alt="picture.name" />
                <a-image class="preview-image" :src="picture.url" :alt="picture.name" />
              </div>
            </a-card>
          </a-col>

          <!-- 图片信息区 -->
          <a-col :sm="24" :md="8" :xl="6">
            <a-card title="图片信息" class="section-animate delay-2">
              <!-- 协同编辑状态 -->
              <div v-if="isCollaborative" class="collaboration-status"
                style="margin-bottom: 16px; padding: 12px; border-radius: 6px; background-color: #f6ffed; border: 1px solid #b7eb8f;">
                <a-space size="middle" align="center">
                  <TeamOutlined style="color: #52c41a;" />
                  <span style="font-weight: 500;">协同编辑模式</span>
                  <a-tag
                    :color="collaborationStatus === 'connected' ? 'green' : collaborationStatus === 'error' ? 'red' : 'default'">
                    {{ collaborationStatus === 'connected' ? '已连接' : collaborationStatus === 'error' ? '连接错误' : '未连接' }}
                  </a-tag>
                </a-space>
                <!-- 在线用户 -->
                <div v-if="onlineUsers.length > 0" style="margin-top: 8px;">
                  <div style="font-size: 12px; color: #666; margin-bottom: 4px;">在线用户：</div>
                  <a-space wrap>
                    <a-tooltip v-for="user in onlineUsers" :key="user.id" :title="user.name">
                      <a-avatar :src="user.avatar" :size="24" />
                    </a-tooltip>
                  </a-space>
                </div>
              </div>
              <a-descriptions :column="1">
                <a-descriptions-item label="作者">
                  <a-space>
                    <a-avatar :size="24" :src="picture.user?.userAvatar" />
                    <div>{{ picture.user?.userName || '未知' }}</div>
                  </a-space>
                </a-descriptions-item>

                <a-descriptions-item label="名称">
                  {{ picture.name || '未命名' }}
                </a-descriptions-item>

                <a-descriptions-item label="简介">
                  {{ picture.introduction || '-' }}
                </a-descriptions-item>

                <a-descriptions-item label="分类">
                  {{ picture.category || '默认' }}
                </a-descriptions-item>

                <a-descriptions-item label="标签">
                  <a-tag v-for="tag in picture.tags" :key="tag" style="margin-right: 4px; margin-bottom: 4px">
                    {{ tag }}
                  </a-tag>
                </a-descriptions-item>

                <a-descriptions-item label="格式">
                  {{ picture.picFormat || '-' }}
                </a-descriptions-item>

                <a-descriptions-item label="宽度">
                  {{ picture.picWidth || '-' }}
                </a-descriptions-item>

                <a-descriptions-item label="高度">
                  {{ picture.picHeight || '-' }}
                </a-descriptions-item>

                <a-descriptions-item label="宽高比">
                  {{ picture.picScale || '-' }}
                </a-descriptions-item>

                <a-descriptions-item label="大小">
                  {{ formatSize(picture.picSize) }}
                </a-descriptions-item>

                <a-descriptions-item label="创建时间">
                  {{ new Date(picture.createTime || new Date()).toLocaleString('zh-CN') }}
                </a-descriptions-item>

                <a-descriptions-item label="编辑时间">
                  {{ new Date(picture.editTime || new Date()).toLocaleString('zh-CN') }}
                </a-descriptions-item>
              </a-descriptions>

              <!-- 操作按钮 -->
              <div class="action-bar">
                <a-space wrap>
                  <a-button type="primary" @click="doDownload" class="action-btn">
                    免费下载
                    <template #icon>
                      <DownloadOutlined />
                    </template>
                  </a-button>
                  <a-button type="primary" ghost @click="doShare" class="action-btn">
                    分享
                    <template #icon>
                      <ShareAltOutlined />
                    </template>
                  </a-button>
                  <a-button type="default" @click="setAsSpaceWallpaper" class="action-btn">
                    设为空间壁纸
                  </a-button>
                  <a-button v-if="canEdit" type="default" @click="doEdit" class="action-btn">
                    编辑
                    <template #icon>
                      <EditOutlined />
                    </template>
                  </a-button>
                  <a-button v-if="canEdit" danger @click="doDelete" class="action-btn">
                    删除
                    <template #icon>
                      <DeleteOutlined />
                    </template>
                  </a-button>
                </a-space>
              </div>
            </a-card>
          </a-col>
        </a-row>
      </a-spin>
    </div>

    <!-- 分享模态框 -->
    <ShareModal ref="shareModalRef" :link="shareLink" />
  </div>
</template>

<style scoped>
.picture-detail-page {
  background-color: #f5f5f5;
  min-height: 100vh;
  padding: 20px;
  box-sizing: border-box;
}

.section-animate {
  opacity: 0;
  transform: translateY(12px);
}

.detail-ready .section-animate {
  animation: detailSectionIn var(--motion-duration-page) var(--motion-ease-standard) forwards;
}

.detail-ready .delay-1 {
  animation-delay: 40ms;
}

.detail-ready .delay-2 {
  animation-delay: 120ms;
}

.picture-detail-page .content-wrapper {
  margin: 80px auto 40px;
  width: 95%;
  max-width: 1400px;
  padding: 32px;
  box-sizing: border-box;
  background-color: white;
  border-radius: 8px;
  box-shadow: 0 2px 10px rgba(85, 61, 193, 0.1);
  min-height: calc(100vh - 160px);
}

.picture-detail-page h2 {
  margin-bottom: 24px;
  color: #333;
  font-size: 24px;
  font-weight: 600;
}

/* 图片展示区样式 */
.picture-detail-page .ant-card {
  margin-bottom: 16px;
  border-radius: 12px;
}

.picture-detail-page .preview-card :deep(.ant-card-body) {
  padding: 16px;
}

.picture-detail-page .preview-stage {
  position: relative;
  min-height: 520px;
  max-height: 72vh;
  border-radius: 10px;
  overflow: hidden;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #0f172a;
}

.picture-detail-page .preview-stage.loading::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(100deg, transparent 30%, rgba(255, 255, 255, 0.18), transparent 70%);
  animation: shimmer 1.2s infinite;
  z-index: 3;
}

.picture-detail-page .preview-bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: blur(18px) brightness(0.52) saturate(1.05);
  transform: scale(1.08);
}

.picture-detail-page .preview-image {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
}

.picture-detail-page .preview-image :deep(img) {
  width: 100%;
  height: 100%;
  max-height: 72vh;
  object-fit: contain;
  padding: 14px;
  border-radius: 10px;
}

.picture-detail-page .action-bar {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}

.picture-detail-page .action-btn {
  transition: transform var(--motion-duration-fast) var(--motion-ease-smooth),
    box-shadow var(--motion-duration-fast) var(--motion-ease-smooth);
}

.picture-detail-page .action-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--motion-shadow-sm);
}

.picture-detail-page .action-btn:active {
  transform: translateY(0) scale(0.98);
}

/* 标签样式 */
.picture-detail-page .ant-tag {
  margin-right: 4px;
  margin-bottom: 4px;
}

@media (max-width: 768px) {
  .picture-detail-page .preview-stage {
    min-height: 320px;
    max-height: 55vh;
  }

  .picture-detail-page .preview-image :deep(img) {
    max-height: 55vh;
    padding: 10px;
  }
}

@keyframes shimmer {
  from {
    transform: translateX(-100%);
  }

  to {
    transform: translateX(100%);
  }
}

@keyframes detailSectionIn {
  from {
    opacity: 0;
    transform: translateY(12px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>