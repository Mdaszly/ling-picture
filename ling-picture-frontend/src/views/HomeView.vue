<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed, watch, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { listPictureVoByPageWithCache, listPictureTagCategory } from '@/API/tupianguanli'
import { message } from 'ant-design-vue'

const router = useRouter()
const route = useRoute()

// 数据
const dataList = ref([])
const total = ref(0)
const loading = ref(true)

// 按标签分类的数据
const tagCategoryData = ref<Record<string, any[]>>({
  '高清': [],
  '热门': [],
  '风景': [],
  '人物': [],
  '动物': []
})
const tagCategoryLoading = ref<Record<string, boolean>>({
  '高清': false,
  '热门': false,
  '风景': false,
  '人物': false,
  '动物': false
})

// 搜索条件
const searchParams = reactive<API.PictureQueryRequest>({
  current: 1,
  pageSize: 12,
  sortField: 'createTime',
  sortOrder: 'descend',
  searchText: '',
  category: '',
  tags: []
})

// 分类和标签选项
const categoryList = ref<string[]>([])
const selectedCategory = ref<string>('all')
const tagList = ref<string[]>([])
const selectedTagList = ref<boolean[]>([])
const hotTags = ref<string[]>([]) // 标签使用次数映射
const homeReady = ref(false)

// 主要标签分类
const mainTagCategories = ref<string[]>(['高清', '热门', '风景', '人物', '动物'])

// 分页参数
const pagination = computed(() => {
  return {
    current: searchParams.current ?? 1,
    pageSize: searchParams.pageSize ?? 12,
    total: total.value,
    // 切换页号时，会修改搜索参数并获取数据
    onChange: (page, pageSize) => {
      searchParams.current = page
      searchParams.pageSize = pageSize
      fetchData()
    },
  }
})

// 获取标签和分类选项
const getTagCategoryOptions = async () => {
  try {
    const res = await listPictureTagCategory()
    if (res.data.code === 0 && res.data.data) {
      // 转换成下拉选项组件接受的格式
      categoryList.value = res.data.data.categoryList ?? []
      tagList.value = res.data.data.tagList ?? []
      selectedTagList.value = new Array(tagList.value.length).fill(false)

      // 设置热门标签
      setHotTags()
    } else {
      message.error('加载分类标签失败，' + res.data.message)
    }
  } catch (error) {
    console.error('加载分类标签失败:', error)
    message.error('加载分类标签失败，网络错误或服务器无响应')
  }
}

// 设置热门标签
const setHotTags = () => {
  // 从标签列表中选择前6个作为热门标签
  // 实际项目中应该从后端获取使用次数大于1的标签
  hotTags.value = tagList.value.slice(0, 6)

  // 如果没有标签，使用默认标签
  if (hotTags.value.length === 0) {
    hotTags.value = ['风景', '人物', '动物', '建筑', '美食', '科技']
  }
}

// 获取数据
const fetchData = async () => {
  loading.value = true
  try {
    // 转换搜索参数
    const params = {
      ...searchParams,
      tags: [],
    }
    if (selectedCategory.value !== 'all') {
      params.category = selectedCategory.value
    }
    selectedTagList.value.forEach((useTag, index) => {
      if (useTag) {
        params.tags.push(tagList.value[index])
      }
    })
    const res = await listPictureVoByPageWithCache(params)
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = res.data.data.total ?? 0
    } else {
      message.error('获取数据失败，' + res.data.message)
    }
  } catch (error) {
    console.error('获取数据失败:', error)
    message.error('获取数据失败，网络错误或服务器无响应')
  } finally {
    loading.value = false
  }
}

// 同步搜索参数到URL
const syncSearchParamsToUrl = () => {
  const query = {
    searchText: searchParams.searchText,
    category: selectedCategory.value,
    tags: selectedTagList.value
      .map((checked, index) => checked ? tagList.value[index] : null)
      .filter(Boolean)
      .join(',')
  }
  router.push({
    path: '/',
    query
  })
}

// 从URL获取搜索参数
const getSearchParamsFromUrl = () => {
  if (route.query.searchText) {
    searchParams.searchText = route.query.searchText as string
  }
  if (route.query.category) {
    selectedCategory.value = route.query.category as string
  }
  if (route.query.tags) {
    const tags = (route.query.tags as string).split(',')
    selectedTagList.value = tagList.value.map(tag => tags.includes(tag))
  }
}

// 选择热门标签
const selectHotTag = (tag: string) => {
  // 找到标签在tagList中的索引
  const index = tagList.value.indexOf(tag)
  if (index > -1) {
    selectedTagList.value = new Array(tagList.value.length).fill(false)
    selectedTagList.value[index] = true
    doSearch()
  }
}

// 搜索
const doSearch = () => {
  // 重置搜索条件
  searchParams.current = 1
  syncSearchParamsToUrl()
  fetchData()
}

// 跳转到图片详情
const doClickPicture = (picture) => {
  router.push({
    path: `/picture/${picture.id}`,
  })
}



const getStaggerStyle = (index: number) => {
  return {
    animationDelay: `${Math.min(index * 35, 280)}ms`
  }
}

// 监听分类和标签变化，同步到URL
watch([selectedCategory, selectedTagList], () => {
  syncSearchParamsToUrl()
}, { deep: true })

// 懒加载图片
const lazyLoadImages = () => {
  const lazyImages = document.querySelectorAll('img.lazy-load')

  const observer = new IntersectionObserver((entries, observer) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        const img = entry.target as HTMLImageElement
        const dataSrc = img.dataset.src

        if (dataSrc) {
          img.src = dataSrc
          img.classList.remove('lazy-load')
          img.classList.add('loaded')
          observer.unobserve(img)
        }
      }
    })
  }, {
    rootMargin: '50px 0px' // 提前50px开始加载
  })

  lazyImages.forEach(img => {
    observer.observe(img)
  })
}

// 页面加载时请求一次
onMounted(() => {
  getTagCategoryOptions().then(() => {
    getSearchParamsFromUrl()
    fetchData().then(() => {
      // 数据加载完成后，等待DOM更新，然后初始化懒加载
      nextTick(() => {
        lazyLoadImages()
        homeReady.value = true
      })
    })
  })
})

// 监听数据变化，重新初始化懒加载
watch(dataList, () => {
  nextTick(() => {
    lazyLoadImages()
  })
}, { deep: true })
</script>

<template>
  <div class="home-view" id="homePage" :class="{ 'home-ready': homeReady }">
    <!-- 背景视频搜索区域 -->
    <div class="search-background">
      <!-- 视频背景 -->
      <video class="background-video" autoplay muted loop>
        <source src="@/assets/0214_x264.mp4" type="video/mp4">
        您的浏览器不支持视频播放。
      </video>
      <!-- 渐变背景叠加层 -->
      <div class="gradient-overlay"></div>
      <!-- 网格背景叠加层 -->
      <div class="grid-overlay"></div>
      <div class="search-background-content">
        <h1 class="hero-title">乐正绫云图库</h1>
        <p class="hero-subtitle">专属设计空间，承载创意之美</p>
        <div class="search-bar">
          <a-input-search placeholder="搜索设计模板、元素、背景、插画、艺术字..." v-model:value="searchParams.searchText" enter-button="搜索"
            size="large" @search="doSearch" style="width: 600px; max-width: 90%;" />
        </div>
      </div>
    </div>

    <div class="content-wrapper">

      <!-- 分类 + 标签 -->
      <div class="category-tabs section-animate delay-1">
        <a-tabs v-model:activeKey="selectedCategory" @change="doSearch" class="custom-tabs">
          <a-tab-pane key="all" tab="全部" />
          <a-tab-pane v-for="category in categoryList" :key="category" :tab="category" />
        </a-tabs>
      </div>

      <!-- 热门标签 -->
      <div class="hot-tags section-animate delay-2" v-if="hotTags.length > 0">
        <span class="tags-label">热门标签：</span>
        <a-space :size="[8, 8]" wrap>
          <a-tag v-for="tag in hotTags" :key="tag" class="hot-tag" @click="selectHotTag(tag)">
            {{ tag }}
          </a-tag>
        </a-space>
      </div>

      <div class="tag-bar section-animate delay-3">
        <span class="tags-label">全部标签：</span>
        <a-space :size="[8, 8]" wrap>
          <a-checkable-tag v-for="(tag, index) in tagList" :key="tag" v-model:checked="selectedTagList[index]"
            @change="doSearch" class="checkable-tag">
            {{ tag }}
          </a-checkable-tag>
        </a-space>
      </div>

      <!-- 图片列表 -->
      <a-list :grid="{ gutter: 16, xs: 1, sm: 2, md: 3, lg: 4, xl: 5, xxl: 6 }" :data-source="dataList"
        :pagination="pagination" :loading="loading">
        <template #renderItem="{ item: picture, index }">
          <a-list-item style="padding: 0" class="stagger-item" :style="getStaggerStyle(index)">
            <!-- 单张图片 -->
            <div class="picture-card" @click="doClickPicture(picture)">
              <div class="picture-wrapper">

                <img :alt="picture.name" :data-src="picture.thumbnailUrl ?? picture.url" class="lazy-load"
                  src="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='100' height='100' viewBox='0 0 100 100'%3E%3Crect width='100' height='100' fill='%23f0f0f0'/%3E%3Ctext x='50%25' y='50%25' font-size='12' text-anchor='middle' dominant-baseline='middle' fill='%23999'%3E加载中...%3C/text%3E%3C/svg%3E" />
                <div class="picture-sheen"></div>
                <div class="picture-overlay">
                  <h3>{{ picture.name }}</h3>
                  <p>{{ picture.introduction || '暂无简介' }}</p>
                  <div class="picture-tags">
                    <a-tag color="green" size="small">{{ picture.category || '默认' }}</a-tag>
                    <a-tag v-for="tag in picture.tags" :key="tag" size="small">{{ tag }}</a-tag>
                  </div>
                </div>
              </div>
            </div>
          </a-list-item>
        </template>
      </a-list>
    </div>
  </div>
</template>

<style scoped>
/* 全局样式 */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
  transition: all 0.3s ease;
}

/* 美化滚动条 */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 4px;
}

::-webkit-scrollbar-thumb {
  background: linear-gradient(135deg, #FF6B9D, #A855F7, #6366F1);
  border-radius: 4px;
}

::-webkit-scrollbar-thumb:hover {
  background: linear-gradient(135deg, #FF6B9D, #A855F7);
}

.home-view {
  background: #f4f6fb;
  min-height: 100vh;
  padding: 0;
  box-sizing: border-box;
  font-family: 'PingFang SC', 'Helvetica Neue', Arial, sans-serif;
  color: #1f2937;
}

.home-view .section-animate {
  opacity: 0;
  transform: translateY(12px);
}

.home-view.home-ready .section-animate {
  animation: sectionIn var(--motion-duration-page) var(--motion-ease-standard) forwards;
}

.home-view.home-ready .delay-1 {
  animation-delay: 40ms;
}

.home-view.home-ready .delay-2 {
  animation-delay: 100ms;
}

.home-view.home-ready .delay-3 {
  animation-delay: 160ms;
}

@keyframes sectionIn {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 背景视频搜索区域 */
.home-view .search-background {
  position: relative;
  height: 300px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  text-align: center;
  margin-bottom: 26px;
  overflow: hidden;
  border-radius: 0 0 18px 18px;
}

/* 视频背景 */
.home-view .background-video {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 20%;
  /* 调整垂直位置，让视频往上移动 */
  z-index: 0;
  animation: parallax 20s ease-in-out infinite alternate;
}

@keyframes parallax {
  from {
    transform: scale(1.05) translate(0, 0);
  }

  to {
    transform: scale(1.1) translate(0, -10px);
  }
}

/* 渐变背景叠加层 */
.home-view .gradient-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(120deg, rgba(15, 23, 42, 0.48), rgba(30, 41, 59, 0.32));
  z-index: 1;
}

/* 网格背景叠加层 */
.home-view .grid-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image: linear-gradient(rgba(255, 255, 255, 0.1) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.1) 1px, transparent 1px);
  background-size: 50px 50px;
  z-index: 1;
}

/* 背景视频覆盖层 */
.home-view .search-background::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(15, 23, 42, 0.26);
  z-index: 1;
}

.home-view .search-background-content {
  position: relative;
  z-index: 2;
  max-width: 800px;
  padding: 0 20px;
  animation: fadeInUp 1s ease-out;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.home-view .hero-title {
  font-size: 34px;
  font-weight: 700;
  margin-bottom: 10px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
  color: #f8fafc;
}

.home-view .hero-subtitle {
  font-size: 16px;
  margin-bottom: 20px;
  color: rgba(248, 250, 252, 0.9);
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.25);
}

/* 搜索框样式 */
.home-view .search-bar {
  display: flex;
  justify-content: center;
  margin-bottom: 32px;
}

.home-view .search-bar .ant-input-search {
  width: 100%;
  max-width: 600px;
  border-radius: 12px;
  overflow: hidden;
  backdrop-filter: blur(10px);
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(226, 232, 240, 0.55);
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.1);
}

.home-view .search-bar .ant-input-search:hover,
.home-view .search-bar .ant-input-search:focus-within {
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.18);
  border-color: rgba(59, 130, 246, 0.48);
}

.home-view .search-bar .ant-input {
  background: transparent;
  border: none;
  color: white;
  font-size: 16px;
}

.home-view .search-bar .ant-input::placeholder {
  color: rgba(255, 255, 255, 0.7);
}

.home-view .search-bar .ant-input-search-button {
  background: linear-gradient(135deg, #2563eb, #1d4ed8);
  border: none;
  border-radius: 0 12px 12px 0;
  font-weight: 600;
  transition: all 0.3s ease;
}

.home-view .search-bar .ant-input-search-button:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.35);
}

.home-view .content-wrapper {
  margin: 0 auto 40px;
  width: 95%;
  max-width: 1400px;
  padding: 32px;
  box-sizing: border-box;
  background-color: #ffffff;
  border-radius: 12px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.08);
  animation: fadeIn 1s ease-out;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 分类标签样式 */
.home-view .category-tabs {
  margin-bottom: 24px;
}

.home-view .custom-tabs .ant-tabs-nav {
  margin-bottom: 24px;
}

.home-view .custom-tabs .ant-tabs-tab {
  font-size: 16px;
  font-weight: 500;
  padding: 12px 24px;
  border-radius: 20px;
  margin: 0 8px;
  transition: all 0.3s ease;
}

.home-view .custom-tabs .ant-tabs-tab:hover {
  background: rgba(255, 107, 157, 0.1);
}

.home-view .custom-tabs .ant-tabs-tab.ant-tabs-tab-active {
  background: linear-gradient(135deg, #FF6B9D, #A855F7);
  color: white;
  box-shadow: 0 4px 15px rgba(255, 107, 157, 0.3);
}

.home-view .custom-tabs .ant-tabs-ink-bar {
  background: linear-gradient(135deg, #FF6B9D, #A855F7);
  height: 3px;
  border-radius: 3px;
}

.home-view .hot-tags {
  margin: 24px 0;
  padding: 20px;
  background: #f8fafc;
  border-radius: 12px;
  border-left: 4px solid #3b82f6;
}

.home-view .tag-bar {
  margin: 24px 0;
  padding: 20px;
  background: #f8fafc;
  border-radius: 12px;
  border-left: 4px solid #64748b;
}

.home-view .tags-label {
  font-size: 16px;
  font-weight: 600;
  margin-right: 16px;
  color: #333;
}

/* 热门标签样式 */
.home-view .hot-tag {
  cursor: pointer;
  border-radius: 16px;
  padding: 4px 16px;
  font-size: 14px;
  font-weight: 500;
  background: #e2e8f0;
  color: #334155;
  border: 1px solid #cbd5e1;
  transition: all 0.3s ease;
}

.home-view .hot-tag:hover {
  transform: translateY(-1px);
  background: #dbeafe;
  color: #1d4ed8;
  border-color: #93c5fd;
  box-shadow: 0 8px 18px rgba(59, 130, 246, 0.15);
}

/* 可检查标签样式 */
.home-view .checkable-tag {
  border-radius: 16px;
  padding: 4px 16px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.home-view .checkable-tag:hover {
  background: rgba(168, 85, 247, 0.1);
  border-color: #A855F7;
}

.home-view .checkable-tag.ant-checkable-tag-checked {
  background: #2563eb;
  color: white;
  border-color: #2563eb;
}

/* 图片卡片样式 */
.home-view .picture-card {
  height: 100%;
  cursor: pointer;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 8px 20px rgba(15, 23, 42, 0.08);
  transition: all 0.3s ease;
  background: white;
}

/* 懒加载图片样式 */
.home-view .lazy-load {
  opacity: 0;
  transition: opacity 0.3s ease;
}

.home-view .loaded {
  opacity: 1;
}

.home-view .picture-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.home-view .picture-card:hover {
  box-shadow: 0 14px 30px rgba(30, 64, 175, 0.2);
  transform: translateY(-6px);
}

.home-view .picture-wrapper {
  position: relative;
  height: 220px;
  overflow: hidden;
  border-radius: 12px 12px 0 0;
}

.home-view .search-similar-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 3;
  width: 30px;
  height: 30px;
  border-radius: 999px;
  color: #fff;
  background: rgba(15, 23, 42, 0.48);
  backdrop-filter: blur(4px);
  transition: transform var(--motion-duration-fast) var(--motion-ease-smooth),
    background-color var(--motion-duration-fast) var(--motion-ease-smooth);
}

.home-view .search-similar-btn:hover {
  transform: scale(1.06);
  background: rgba(37, 99, 235, 0.78);
}

.home-view .picture-sheen {
  position: absolute;
  inset: 0;
  background: linear-gradient(115deg, transparent 30%, rgba(255, 255, 255, 0.28) 50%, transparent 70%);
  transform: translateX(-135%);
  transition: transform 620ms var(--motion-ease-standard);
  pointer-events: none;
  z-index: 1;
}

.home-view .picture-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.home-view .picture-card:hover .picture-wrapper img {
  transform: scale(1.15);
}

.home-view .picture-card:hover .picture-sheen {
  transform: translateX(130%);
}

/* 悬浮遮罩效果 */
.home-view .picture-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: linear-gradient(to top, rgba(15, 23, 42, 0.88), transparent);
  color: white;
  padding: 20px;
  transform: translateY(100%);
  transition: transform 0.3s ease;
  border-radius: 0 0 12px 12px;
  z-index: 2;
}

.home-view .picture-card:hover .picture-overlay {
  transform: translateY(0);
}

.home-view .picture-overlay h3 {
  margin: 0 0 12px 0;
  font-size: 16px;
  font-weight: 600;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.5);
}

.home-view .picture-overlay p {
  margin: 0 0 16px 0;
  font-size: 13px;
  line-height: 1.4;
  opacity: 0.9;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);
}

/* 标签样式 */
.home-view .picture-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.home-view .picture-tags .ant-tag {
  font-size: 11px;
  padding: 3px 10px;
  border-radius: 12px;
  background: rgba(148, 163, 184, 0.22);
  border: 1px solid rgba(226, 232, 240, 0.38);
  color: white;
}

.home-view .stagger-item {
  opacity: 0;
  transform: translateY(10px);
}

.home-view.home-ready .stagger-item {
  animation: cardIn var(--motion-duration-page) var(--motion-ease-standard) forwards;
}

@keyframes cardIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 响应式设计 */
@media (max-width: 768px) {
  .home-view .content-wrapper {
    padding: 20px;
  }

  .home-view .custom-tabs .ant-tabs-tab {
    padding: 8px 16px;
    font-size: 14px;
  }
}
</style>