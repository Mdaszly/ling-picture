<template>
  <div class="my-space-page" :style="spacePageStyle" :class="{ 'space-ready': spaceReady }">
    <!-- 空间信息 -->
    <div class="space-info section-animate delay-1">
      <div class="space-header">
        <h2>{{ spaceInfo.spaceName || '我的空间' }}</h2>
        <div class="space-stats">
          <div class="stat-item">
            <span class="stat-label">空间等级</span>
            <span class="stat-value">{{ spaceLevelText }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-label">使用情况</span>
            <span class="stat-value">{{ spaceUsage }} MB / {{ spaceTotal }} MB</span>
          </div>
          <div class="stat-item">
            <span class="stat-label">使用比例</span>
            <span class="stat-value">{{ usagePercentage }}%</span>
          </div>
        </div>
      </div>

      <!-- 空间使用进度条 -->
      <div class="usage-progress">
        <a-progress :percent="usagePercentage" :status="usageStatus" :stroke-color="usageColor" size="small" />
      </div>

      <!-- 操作按钮 -->
      <div class="action-buttons">
        <a-button type="primary" @click="createModalVisible = true">
          <PlusOutlined /> 创建图片
        </a-button>
        <a-button @click="doBatchEdit">
          <EditOutlined /> 批量编辑
        </a-button>
        <a-button :href="`/space_analyze?spaceId=${currentSpaceId}`" target="_blank">
          空间分析
        </a-button>
        <a-button @click="goToWallpaperDetail">
          更改壁纸
        </a-button>
      </div>
    </div>

    <!-- 图片列表 -->
    <div class="image-grid section-animate delay-2">
      <div class="grid-header">
        <h3>我的图片</h3>
        <div class="search-panel">
          <div class="search-box">
            <a-input v-model:value="searchParams.keyword" placeholder="关键词" class="search-input" allow-clear
              @keyup.enter="fetchImages">
              <template #prefix>
                <SearchOutlined />
              </template>
            </a-input>
            <a-input v-model:value="searchParams.category" placeholder="分类" class="search-input-small" allow-clear
              @keyup.enter="fetchImages" />
            <a-input v-model:value="searchParams.tagsText" placeholder="标签（逗号分隔）" class="search-input-medium"
              allow-clear @keyup.enter="fetchImages" />
            <a-button type="primary" @click="fetchImages">
              搜索
            </a-button>
            <a-button type="default" @click="handleRefreshColor">
              刷新颜色
            </a-button>
            <a-tooltip title="详细查询">
              <a-button type="text" class="detail-toggle" @click="showAdvancedSearch = !showAdvancedSearch">
                <DownOutlined v-if="!showAdvancedSearch" />
                <UpOutlined v-else />
              </a-button>
            </a-tooltip>
          </div>
          <div v-if="showAdvancedSearch" class="advanced-search">
            <a-input v-model:value="searchParams.name" placeholder="图片名称" allow-clear class="advanced-item" />
            <a-input v-model:value="searchParams.introduction" placeholder="简介关键词" allow-clear class="advanced-item" />
            <a-input v-model:value="searchParams.picFormat" placeholder="格式（如 webp/png）" allow-clear
              class="advanced-item" />
            <a-input-number v-model:value="searchParams.picWidth" placeholder="宽度" :min="1"
              class="advanced-item advanced-number" />
            <a-input-number v-model:value="searchParams.picHeight" placeholder="高度" :min="1"
              class="advanced-item advanced-number" />
            <a-range-picker v-model:value="searchParams.editTimeRange" show-time class="advanced-item advanced-range" />
          </div>
          <!-- 按颜色搜索 -->
          <div class="color-search-section" style="margin-top: 16px">
            <a-form-item label="按颜色搜索">
              <div style="display: flex; align-items: center; gap: 10px">
                <a-button type="default" @click="toggleColorPicker" style="width: 120px">
                  选择颜色
                </a-button>
                <div
                  :style="{ width: '40px', height: '40px', borderRadius: '4px', backgroundColor: pureColor, border: '1px solid #d9d9d9' }">
                </div>
                <ColorPicker v-model:pureColor="pureColor" @pureColorChange="onColorChange"
                  v-model:show="showColorPicker" />
              </div>
            </a-form-item>
          </div>
        </div>
      </div>

      <!-- 图片卡片 -->
      <div class="grid-content">
        <div v-if="loading" class="loading">
          <div class="skeleton-container">
            <div v-for="i in 8" :key="i" class="skeleton-card">
              <div class="skeleton-img"></div>
              <div class="skeleton-content">
                <div class="skeleton-title"></div>
                <div class="skeleton-tags"></div>
                <div class="skeleton-actions"></div>
              </div>
            </div>
          </div>
        </div>
        <div v-else-if="images.length === 0" class="empty">
          <a-empty description="暂无图片" />
        </div>
        <div v-else class="image-cards">
          <div v-for="(image, index) in images" :key="image.id" class="image-card card-stagger"
            :style="getCardDelayStyle(index)">
            <div class="card-img" @click="handleImageClick(image)">
              <img :src="image.thumbnailUrl || image.url" :alt="image.name" class="lazy-load" />
              <div class="card-overlay">
                <h4>{{ image.name || `图片 ${image.id}` }}</h4>
                <p>{{ image.introduction || '精美图片，点击查看详情' }}</p>
              </div>
            </div>
            <div class="card-info">
              <div class="card-name">{{ image.name || image.id }}</div>
              <div class="card-tags">
                <span class="tag category-tag">{{ image.category || '默认分类' }}</span>
                <span v-for="tag in (image.tags || ['默认'])" :key="tag" class="tag">{{ tag }}</span>
              </div>
              <div class="card-actions">
                <a-button type="link" @click="handleEdit(image)">编辑</a-button>
                <a-button type="link" @click="goSearchByPicture(image)">搜索</a-button>
                <a-button type="link" @click="(e) => handleShare(image, e)">分享</a-button>
                <a-popconfirm title="确定要删除此图片吗？" @confirm="handleDelete(image.id)" ok-text="确定" cancel-text="取消">
                  <a-button type="link" danger>删除</a-button>
                </a-popconfirm>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination" v-if="total > 0">
        <a-pagination :current="searchParams.current" :page-size="searchParams.pageSize" :total="total"
          @change="handlePageChange" show-size-changer :page-size-options="['10', '20', '30', '40']"
          @showSizeChange="handleSizeChange" style="margin-top: 24px; text-align: center" />
      </div>
    </div>

    <!-- 分享模态框 -->
    <ShareModal ref="shareModalRef" :link="shareLink" />

    <!-- 编辑图片模态框 -->
    <a-modal v-model:open="editModalVisible" title="编辑图片" @ok="handleEditSubmit" @cancel="editModalVisible = false">
      <a-form :model="editForm" layout="vertical">
        <a-form-item label="图片名称" name="pictureName" :rules="[{ required: true, message: '请输入图片名称' }]">
          <a-input v-model:value="editForm.pictureName" placeholder="请输入图片名称" />
        </a-form-item>
        <a-form-item label="图片描述" name="pictureDescription">
          <a-input-textarea v-model:value="editForm.pictureDescription" placeholder="请输入图片描述" rows="3" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 创建图片模态框 -->
    <a-modal v-model:open="createModalVisible" title="创建图片" @cancel="createModalVisible = false" width="800px"
      footer="null">
      <AddPicturePage @success="handleCreateSuccess" @cancel="createModalVisible = false" :space-id="currentSpaceId" />
    </a-modal>

    <!-- 批量编辑图片模态框 -->
    <BatchEditModal ref="batchEditPictureModalRef" :spaceId="currentSpaceId" :pictureList="images"
      :onSuccess="onBatchEditPictureSuccess" />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { message, Modal, notification } from 'ant-design-vue'
import { EditOutlined, DeleteOutlined, UploadOutlined, PlusOutlined, SearchOutlined, DownOutlined, UpOutlined } from '@ant-design/icons-vue'
import { listPictureVoByPage, deletePicture, editPicture, searchPictureByColor, refreshPictureColor } from '@/API/tupianguanli'
import { listSpaceVoByPage } from '@/API/kongjianguanli'
import { getLoginUser } from '@/API/userController'
import { SPACE_LEVEL_MAP, SPACE_TYPE_ENUM } from '@/constant/space'
import { useRouter } from 'vue-router'
import AddPicturePage from './AddPicturePage.vue'
import ShareModal from '@/components/ShareModal.vue'
import BatchEditModal from '@/components/BatchEditModal.vue'
import { ColorPicker } from 'vue3-colorpicker'
import 'vue3-colorpicker/style.css'

// 空间信息
const spaceInfo = reactive({
  spaceName: '我的空间',
  spaceLevel: 0,
  usedSize: 0,
  maxSize: 1024 // 1GB
})

const router = useRouter()
const currentUserId = ref<number>()
const currentSpaceId = ref<number>()
const spaceWallpaperUrl = ref('')
const spaceWallpaperPictureId = ref<number>()
const spaceReady = ref(false)

const spacePageStyle = computed(() => {
  if (!spaceWallpaperUrl.value) {
    return {}
  }
  return {
    backgroundImage: `linear-gradient(rgba(248, 250, 252, 0.88), rgba(248, 250, 252, 0.92)), url(${spaceWallpaperUrl.value})`,
    backgroundSize: 'cover',
    backgroundPosition: 'center',
    backgroundAttachment: 'fixed',
  }
})

const loadSpaceWallpaper = () => {
  if (!currentSpaceId.value) {
    spaceWallpaperUrl.value = ''
    return
  }
  const wallpaperMapKey = 'space_wallpaper_map_v1'
  const raw = localStorage.getItem(wallpaperMapKey)
  if (!raw) {
    spaceWallpaperUrl.value = ''
    return
  }
  try {
    const wallpaperMap = JSON.parse(raw)
    const wallpaper = wallpaperMap[String(currentSpaceId.value)]
    spaceWallpaperUrl.value = wallpaper?.url || ''
    spaceWallpaperPictureId.value = wallpaper?.pictureId
  } catch (e) {
    console.error('读取空间壁纸失败:', e)
    spaceWallpaperUrl.value = ''
    spaceWallpaperPictureId.value = undefined
  }
}

const goToWallpaperDetail = () => {
  if (!spaceWallpaperPictureId.value) {
    message.info('当前空间还没有设置壁纸，请先在图片详情页点击"设为空间壁纸"')
    return
  }
  router.push(`/picture/${spaceWallpaperPictureId.value}`)
}

const getCardDelayStyle = (index: number) => {
  return {
    animationDelay: `${Math.min(index * 35, 280)}ms`
  }
}

// 空间等级文本
const spaceLevelText = computed(() => {
  return SPACE_LEVEL_MAP[spaceInfo.spaceLevel] || '普通版'
})

// 空间使用情况
const spaceUsage = computed(() => {
  return Math.round(spaceInfo.usedSize / 1024 / 1024 * 100) / 100
})

const spaceTotal = computed(() => {
  return Math.round(spaceInfo.maxSize / 1024 / 1024 * 100) / 100
})

// 使用比例
const usagePercentage = computed(() => {
  if (spaceInfo.maxSize === 0) return 0
  const percentage = (spaceInfo.usedSize / spaceInfo.maxSize) * 100
  return Math.min(100, Math.round(percentage))
})

// 使用状态
const usageStatus = computed(() => {
  if (usagePercentage.value >= 90) return 'exception'
  if (usagePercentage.value >= 70) return 'warning'
  return 'normal'
})

// 使用颜色
const usageColor = computed(() => {
  if (usagePercentage.value >= 90) return '#ff4d4f'
  if (usagePercentage.value >= 70) return '#faad14'
  return '#52c41a'
})

// 图片数据
const images = ref([])
const total = ref(0)
const loading = ref(false)
const showAdvancedSearch = ref(false)

// 搜索参数
const searchParams = reactive({
  current: 1,
  pageSize: 8,
  keyword: '',
  category: '',
  tagsText: '',
  name: '',
  introduction: '',
  picFormat: '',
  picWidth: undefined as number | undefined,
  picHeight: undefined as number | undefined,
  editTimeRange: undefined as any,
})

// 编辑模态框
const editModalVisible = ref(false)
const editForm = reactive({
  id: '',
  pictureName: '',
  pictureDescription: ''
})

// 创建图片模态框
const createModalVisible = ref(false)

// 分享模态框引用
const shareModalRef = ref()
// 分享链接
const shareLink = ref<string>('')

// 批量编辑图片模态框引用
const batchEditPictureModalRef = ref()
// 批量编辑成功后，刷新数据
const onBatchEditPictureSuccess = () => {
  fetchImages()
}

// 打开批量编辑弹窗
const doBatchEdit = () => {
  if (batchEditPictureModalRef.value) {
    batchEditPictureModalRef.value.openModal()
  }
}

// 处理创建图片成功
const handleCreateSuccess = () => {
  createModalVisible.value = false
  fetchImages()
}

// 分享
const handleShare = (picture: any, e: Event) => {
  if (e) {
    e.stopPropagation()
  }
  shareLink.value = `${window.location.protocol}//${window.location.host}/picture/${picture.id}`
  if (shareModalRef.value) {
    shareModalRef.value.openModal()
  }
}

// 获取空间信息
const fetchSpaceInfo = async () => {
  try {
    // 获取当前登录用户信息
    const userRes = await getLoginUser()
    console.log('用户信息:', userRes.data)
    if (userRes.data.code === 0 && userRes.data.data) {
      const userId = userRes.data.data.id
      currentUserId.value = userId
      console.log('当前用户 ID:', currentUserId.value)

      // 查询用户的空间列表
      const spaceRes = await listSpaceVoByPage({
        userId: userId,
        current: 1,
        pageSize: 10
      })
      console.log('空间列表:', spaceRes.data)

      if (spaceRes.data.code === 0 && spaceRes.data.data && spaceRes.data.data.records.length > 0) {
        // 仅使用私有空间（团队空间在侧栏「我的团队」中进入）
        const space =
          spaceRes.data.data.records.find((s) => s.spaceType === SPACE_TYPE_ENUM.PRIVATE) ??
          spaceRes.data.data.records[0]
        spaceInfo.spaceName = space.spaceName || '我的空间'
        spaceInfo.spaceLevel = space.spaceLevel || 0
        spaceInfo.usedSize = space.totalSize || 0
        spaceInfo.maxSize = space.maxSize || 1024
        currentSpaceId.value = space.id
        console.log('当前空间 ID:', currentSpaceId.value)
        loadSpaceWallpaper()
      }
    }
  } catch (error) {
    console.error('获取空间信息失败:', error)
    message.error('获取空间信息失败')
  }
}

// 获取图片列表
const fetchImages = async () => {
  loading.value = true
  spaceReady.value = false
  try {
    if (!currentSpaceId.value) {
      images.value = []
      total.value = 0
      return
    }

    console.log('调用 listPictureVoByPage，spaceId:', currentSpaceId.value)
    // 按当前空间 id 精准查询，避免仅按 userId/nullSpaceId 导致结果遗漏
    const res = await listPictureVoByPage({
      current: searchParams.current,
      pageSize: searchParams.pageSize,
      searchText: searchParams.keyword,
      spaceId: currentSpaceId.value,
      category: searchParams.category || undefined,
      tags: searchParams.tagsText
        ? searchParams.tagsText.split(',').map((tag) => tag.trim()).filter(Boolean)
        : undefined,
      name: searchParams.name || undefined,
      introduction: searchParams.introduction || undefined,
      picFormat: searchParams.picFormat || undefined,
      picWidth: searchParams.picWidth,
      picHeight: searchParams.picHeight,
      startEditTime: searchParams.editTimeRange?.[0]?.toISOString?.(),
      endEditTime: searchParams.editTimeRange?.[1]?.toISOString?.(),
    })
    console.log('图片列表 API 返回:', res.data)

    if (res.data.code === 0 && res.data.data) {
      const allImages = res.data.data.records || []
      // 兜底过滤：避免后端返回 string/number 类型不一致导致误过滤
      images.value = allImages.filter(
        (image: any) => String(image.spaceId) === String(currentSpaceId.value)
      )
      total.value = images.value.length
      console.log('原始图片数量:', allImages.length)
      console.log('过滤后图片数量:', images.value.length)
    } else {
      message.error('获取图片列表失败，' + (res.data.message || '未知错误'))
      images.value = []
      total.value = 0
    }

    nextTick(() => {
      spaceReady.value = true
    })
  } catch (error) {
    console.error('获取图片列表失败:', error)
    message.error('获取图片列表失败，网络错误或服务器无响应')
    images.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 处理分页变化
const handlePageChange = (page: number) => {
  searchParams.current = page
  fetchImages()
}

// 处理每页大小变化
const handleSizeChange = (current: number, pageSize: number) => {
  searchParams.current = current
  searchParams.pageSize = pageSize
  fetchImages()
}

// 处理编辑
const handleEdit = (image: any) => {
  editForm.id = image.id
  editForm.pictureName = image.name
  editForm.pictureDescription = image.introduction || ''
  editModalVisible.value = true
}

// 处理图片点击
const handleImageClick = (image: any) => {
  router.push(`/picture/${image.id}`)
}

const goSearchByPicture = (image: any) => {
  if (!image?.id) return
  router.push({
    path: '/search_picture',
    query: {
      pictureId: image.id
    }
  })
}

// 颜色值
const pureColor = ref('#000000')
const showColorPicker = ref(false)

// 按颜色搜索
const onColorChange = async (color: string) => {
  try {
    pureColor.value = color
    // 确保颜色格式正确转换为带 0x 前缀的 16 进制格式
    let formattedColor = color

    // 处理 RGB 格式的颜色
    if (color.startsWith('rgb')) {
      // 提取 RGB 值
      const rgbMatch = color.match(/rgb\((\d+),\s*(\d+),\s*(\d+)\)/)
      if (rgbMatch) {
        const r = parseInt(rgbMatch[1])
        const g = parseInt(rgbMatch[2])
        const b = parseInt(rgbMatch[3])
        // 转换为十六进制
        formattedColor = '#' + ((1 << 24) + (r << 16) + (g << 8) + b).toString(16).slice(1)
      }
    }

    // 转换为带 0x 前缀的格式
    formattedColor = formattedColor.replace('#', '0x')

    const res = await searchPictureByColor({
      picColor: formattedColor,
      spaceId: Number(currentSpaceId.value),
    })
    if (res.data.code === 0 && res.data.data) {
      const data = res.data.data || []
      images.value = data
      total.value = data.length
    } else {
      message.error('获取数据失败，' + (res.data.message || '未知错误'))
    }
  } catch (error) {
    console.error('按颜色搜索失败:', error)
    message.error('按颜色搜索失败，请检查网络连接')
  }
}

// 切换颜色选择器显示状态
const toggleColorPicker = () => {
  showColorPicker.value = !showColorPicker.value
}

// 刷新图片主色调
const handleRefreshColor = async () => {
  try {
    if (!currentSpaceId.value) {
      message.error('请先获取空间信息')
      return
    }

    loading.value = true
    const res = await refreshPictureColor({
      spaceId: currentSpaceId.value
    })

    if (res.data.code === 0 && res.data.data !== undefined) {
      const updatedCount = res.data.data
      message.success(`成功更新 ${updatedCount} 张图片的主色调`)
      // 刷新图片列表
      await fetchImages()
    } else {
      message.error('刷新颜色失败，' + (res.data.message || '未知错误'))
    }
  } catch (error) {
    console.error('刷新颜色失败:', error)
    message.error('刷新颜色失败，请检查网络连接')
  } finally {
    loading.value = false
  }
}

// 处理编辑提交
const handleEditSubmit = async () => {
  try {
    const res = await editPicture({
      id: editForm.id,
      pictureName: editForm.pictureName,
      pictureDescription: editForm.pictureDescription
    })
    if (res.data.code === 0) {
      message.success('编辑成功')
      editModalVisible.value = false
      fetchImages()
    } else {
      message.error('编辑失败，' + (res.data.message || '未知错误'))
    }
  } catch (error) {
    console.error('编辑失败:', error)
    message.error('编辑失败，网络错误或服务器无响应')
  }
}

// 处理删除
const handleDelete = async (id: string) => {
  try {
    const res = await deletePicture({ ids: [id] })
    if (res.data.code === 0) {
      message.success('删除成功')
      fetchImages()
    } else {
      message.error('删除失败，' + (res.data.message || '未知错误'))
    }
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败，网络错误或服务器无响应')
  }
}

// 图片懒加载 - 简化实现
const lazyLoadImages = () => {
  // 移除 lazy-load 类，因为我们直接使用 src 属性
  const lazyImages = document.querySelectorAll('img.lazy-load')
  lazyImages.forEach(img => {
    img.classList.remove('lazy-load')
    img.classList.add('loaded')
  })

  // 为所有图片添加加载完成事件
  const allImages = document.querySelectorAll('.card-img img')
  allImages.forEach(img => {
    if (img.complete) {
      img.classList.add('loaded')
    } else {
      img.addEventListener('load', () => {
        img.classList.add('loaded')
      })
    }
  })
}

// 页面加载
onMounted(async () => {
  // 先获取空间信息（包含用户 ID）
  await fetchSpaceInfo()
  loadSpaceWallpaper()
  // 然后获取图片列表
  await fetchImages()
  nextTick(() => {
    spaceReady.value = true
  })
  // 执行懒加载
  lazyLoadImages()
})
</script>

<style scoped>
.my-space-page {
  background-color: #f5f5f5;
  min-height: 100%;
  padding: 20px;
  box-sizing: border-box;
  transition: background-position var(--motion-duration-page) var(--motion-ease-standard);
}

.my-space-page.space-ready {
  background-position: center;
}

.space-info {
  background-color: white;
  padding: 24px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  margin-bottom: 32px;
  backdrop-filter: blur(4px);
}

.action-buttons {
  margin-top: 24px;
  display: flex;
  gap: 12px;
}

/* 空间头部信息 */
.space-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.space-header h2 {
  margin: 0;
  color: #333;
  font-size: 20px;
  font-weight: 600;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.usage-badge {
  font-size: 14px;
  color: #666;
}

/* 图片列表 */
.image-grid {
  background-color: white;
  padding: 24px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  min-height: 500px;
  backdrop-filter: blur(4px);
}

.section-animate {
  opacity: 0;
  transform: translateY(12px);
}

.space-ready .section-animate {
  animation: sectionFadeIn var(--motion-duration-page) var(--motion-ease-standard) forwards;
}

.space-ready .delay-1 {
  animation-delay: 40ms;
}

.space-ready .delay-2 {
  animation-delay: 110ms;
}

.grid-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
}

.grid-header h3 {
  margin: 0;
  font-size: 22px;
  font-weight: 600;
}

.search-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.search-box {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  padding: 10px 14px;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #eef2f7;
  width: 100%;
}

.color-search-section {
  margin-top: 16px;
  padding: 10px 14px;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #eef2f7;
}

.color-search-section .ant-form-item {
  margin: 0;
}

.search-input {
  flex: 1;
  min-width: 200px;
}

.search-input-small {
  width: 140px;
}

.search-input-medium {
  width: 180px;
}



.detail-toggle {
  color: #64748b;
}

.advanced-search {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding: 12px;
  border-radius: 10px;
  border: 1px dashed #dbe6f3;
  background: rgba(248, 250, 252, 0.75);
}

.advanced-item {
  width: 180px;
}

.advanced-number {
  width: 120px;
}

.advanced-range {
  width: 320px;
}

/* 图片卡片 */
.image-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 24px;
}

.image-card {
  background: #ffffff;
  border: 1px solid #edf1f6;
  border-radius: 14px;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06);
  cursor: pointer;
}

.image-card:hover {
  box-shadow: 0 16px 32px rgba(59, 130, 246, 0.22);
  transform: translateY(-6px) scale(1.02);
  border-color: #3b82f6;
}

.image-card:active {
  transform: translateY(-2px) scale(0.98);
  box-shadow: 0 8px 16px rgba(59, 130, 246, 0.18);
}

.card-stagger {
  opacity: 0;
  transform: translateY(10px);
}

.space-ready .card-stagger {
  animation: cardFadeIn var(--motion-duration-page) var(--motion-ease-standard) forwards;
}

.card-img {
  position: relative;
  width: 100%;
  height: 200px;
  overflow: hidden;
  background: #f0f4f8;
  cursor: pointer;
}

.card-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease, opacity 0.5s ease;
  opacity: 0;
}

.card-img img.loaded {
  opacity: 1;
}

.image-card:hover .card-img img {
  transform: scale(1.08);
}

.card-overlay {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 14px;
  color: #fff;
  background: linear-gradient(to top, rgba(15, 23, 42, 0.86), rgba(15, 23, 42, 0.05));
  transform: translateY(100%);
  transition: transform 0.28s ease;
}

.image-card:hover .card-overlay {
  transform: translateY(0);
}

.card-overlay h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.card-overlay p {
  margin: 6px 0 0;
  font-size: 12px;
  opacity: 0.92;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

@keyframes sectionFadeIn {
  from {
    opacity: 0;
    transform: translateY(12px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes cardFadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.card-info {
  padding: 14px 14px 12px;
}

.card-name {
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin-bottom: 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-tags {
  margin-bottom: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.tag {
  display: inline-block;
  padding: 3px 10px;
  background: #f0f7ff;
  color: #2563eb;
  font-size: 12px;
  border-radius: 999px;
  border: 1px solid #dbeafe;
}

.category-tag {
  background: #eef2ff;
  color: #4f46e5;
  border-color: #c7d2fe;
}

.card-actions {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
}

.card-actions .ant-btn {
  font-size: 12px;
  padding: 0 8px;
  height: 24px;
  line-height: 22px;
  transition: all 0.2s ease;
  border-radius: 6px;
}

.card-actions .ant-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.2);
}

.card-actions .ant-btn:active {
  transform: translateY(0) scale(0.96);
}

/* 加载和空状态 */
.loading {
  min-height: 400px;
  padding: 20px 0;
}

.skeleton-container {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 24px;
}

.skeleton-card {
  background: #ffffff;
  border: 1px solid #edf1f6;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06);
}

.skeleton-img {
  width: 100%;
  height: 200px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: skeleton-loading 1.5s ease-in-out infinite;
}

.skeleton-content {
  padding: 14px;
}

.skeleton-title {
  height: 16px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: skeleton-loading 1.5s ease-in-out infinite;
  border-radius: 4px;
  margin-bottom: 12px;
  width: 70%;
}

.skeleton-tags {
  height: 12px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: skeleton-loading 1.5s ease-in-out infinite;
  border-radius: 4px;
  margin-bottom: 16px;
  width: 90%;
}

.skeleton-actions {
  height: 24px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: skeleton-loading 1.5s ease-in-out infinite;
  border-radius: 4px;
  width: 60%;
}

@keyframes skeleton-loading {
  0% {
    background-position: 200% 0;
  }

  100% {
    background-position: -200% 0;
  }
}

.empty {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
}

/* 分页 */
.pagination {
  margin-top: 24px;
  text-align: center;
}

.pagination-info {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .space-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .header-actions {
    width: 100%;
    justify-content: space-between;
  }

  .grid-header {
    flex-direction: column;
    align-items: stretch;
  }

  .search-box {
    width: 100%;
  }

  .search-input,
  .search-input-small,
  .search-input-medium {
    width: 100%;
  }

  .advanced-item,
  .advanced-number,
  .advanced-range {
    width: 100%;
  }

  .image-cards {
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    gap: 16px;
  }

  .card-img {
    height: 120px;
  }

  .card-actions {
    flex-direction: column;
    gap: 4px;
  }

  .card-actions .ant-btn {
    width: 100%;
    text-align: center;
  }
}
</style>
