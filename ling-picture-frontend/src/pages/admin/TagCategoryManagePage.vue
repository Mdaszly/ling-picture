<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { listPictureTagCategory } from '@/API/tupianguanli'

// 标签和分类数据
const tagList = ref<string[]>([])
const categoryList = ref<string[]>([])
const loading = ref(true)

// 编辑状态
const editingTag = ref<string>('')
const editingCategory = ref<string>('')

// 获取标签和分类
const fetchTagCategory = async () => {
  loading.value = true
  try {
    const res = await listPictureTagCategory()
    if (res.data.code === 0 && res.data.data) {
      tagList.value = res.data.data.tagList || []
      categoryList.value = res.data.data.categoryList || []
    } else {
      message.error('获取标签分类失败，' + res.data.message)
    }
  } catch (error) {
    console.error('获取标签分类失败:', error)
    message.error('获取标签分类失败，网络错误或服务器无响应')
  } finally {
    loading.value = false
  }
}

// 添加标签
const addTag = () => {
  if (editingTag.value.trim()) {
    if (!tagList.value.includes(editingTag.value.trim())) {
      tagList.value.push(editingTag.value.trim())
      editingTag.value = ''
    } else {
      message.error('标签已存在')
    }
  }
}

// 删除标签
const deleteTag = (tag: string) => {
  const index = tagList.value.indexOf(tag)
  if (index > -1) {
    tagList.value.splice(index, 1)
  }
}

// 添加分类
const addCategory = () => {
  if (editingCategory.value.trim()) {
    if (!categoryList.value.includes(editingCategory.value.trim())) {
      categoryList.value.push(editingCategory.value.trim())
      editingCategory.value = ''
    } else {
      message.error('分类已存在')
    }
  }
}

// 删除分类
const deleteCategory = (category: string) => {
  const index = categoryList.value.indexOf(category)
  if (index > -1) {
    categoryList.value.splice(index, 1)
  }
}

// 页面加载时获取数据
onMounted(() => {
  fetchTagCategory()
})
</script>

<template>
  <div class="tag-category-manage-page">
    <div class="content-wrapper">
      <h2>标签分类管理</h2>

      <a-spin :spinning="loading">
        <a-row :gutter="[16, 16]">
          <!-- 标签管理 -->
          <a-col :sm="24" :md="12">
            <a-card title="标签管理">
              <div style="margin-bottom: 16px">
                <a-input v-model:value="editingTag" placeholder="输入新标签" style="width: 200px; margin-right: 8px"
                  @keyup.enter="addTag" />
                <a-button type="primary" @click="addTag">添加</a-button>
              </div>
              <a-space :size="[8, 8]" wrap>
                <a-tag v-for="tag in tagList" :key="tag" closable @close="deleteTag(tag)"
                  style="font-size: 14px; padding: 4px 12px">
                  {{ tag }}
                </a-tag>
              </a-space>
            </a-card>
          </a-col>

          <!-- 分类管理 -->
          <a-col :sm="24" :md="12">
            <a-card title="分类管理">
              <div style="margin-bottom: 16px">
                <a-input v-model:value="editingCategory" placeholder="输入新分类" style="width: 200px; margin-right: 8px"
                  @keyup.enter="addCategory" />
                <a-button type="primary" @click="addCategory">添加</a-button>
              </div>
              <a-space :size="[8, 8]" wrap>
                <a-tag v-for="category in categoryList" :key="category" color="blue" closable
                  @close="deleteCategory(category)" style="font-size: 14px; padding: 4px 12px">
                  {{ category }}
                </a-tag>
              </a-space>
            </a-card>
          </a-col>
        </a-row>
      </a-spin>
    </div>
  </div>
</template>

<style scoped>
.tag-category-manage-page {
  background-color: #f5f5f5;
  min-height: 100vh;
  padding: 20px;
  box-sizing: border-box;
}

.tag-category-manage-page .content-wrapper {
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

.tag-category-manage-page h2 {
  margin-bottom: 24px;
  color: #333;
  font-size: 24px;
  font-weight: 600;
}

/* 卡片样式 */
.tag-category-manage-page .ant-card {
  margin-bottom: 16px;
}

/* 标签样式 */
.tag-category-manage-page .ant-tag {
  margin-right: 8px;
  margin-bottom: 8px;
}
</style>