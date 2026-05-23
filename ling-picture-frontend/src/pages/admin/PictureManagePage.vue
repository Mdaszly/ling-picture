<template>
  <div class="picture-manage-page">
    <div class="content-wrapper">
      <!-- 标题和创建按钮 -->
      <a-flex justify="space-between" style="margin-bottom: 24px">
        <h2>图片管理</h2>
        <a-space>
          <a-button type="primary" href="/add_picture" target="_blank">+ 创建图片</a-button>
          <a-button type="primary" href="/add_picture/batch" target="_blank" ghost>+ 批量创建图片</a-button>
          <Popconfirm title="确定要刷新缓存吗？" description="刷新缓存会清除所有图片列表缓存，可能会影响系统性能，建议在低峰期执行" @confirm="handleRefreshCache"
            ok-text="确定" cancel-text="取消">
            <a-button type="primary" danger ghost>刷新缓存</a-button>
          </Popconfirm>
        </a-space>
      </a-flex>

      <!-- 审核原因模态框 -->
      <a-modal v-model:visible="reviewModalVisible" :title="reviewModalTitle" @ok="handleReviewSubmit"
        @cancel="reviewModalVisible = false" width="500">
        <div style="padding: 20px">
          <div style="margin-bottom: 16px">
            <label style="display: block; margin-bottom: 8px; font-weight: 500">审核原因</label>
            <textarea v-model="reviewForm.reviewMessage" rows="4" :placeholder="reviewPlaceholder"
              style="width: 100%; padding: 8px; border: 1px solid #d9d9d9; border-radius: 4px; resize: vertical"></textarea>
          </div>
        </div>
      </a-modal>

      <!-- 搜索表单 -->
      <a-form layout="inline" :model="searchParams" @finish="doSearch" style="margin-bottom: 24px">
        <a-form-item label="关键词" name="searchText">
          <a-input v-model:value="searchParams.searchText" placeholder="从名称和简介搜索" allow-clear style="width: 200px" />
        </a-form-item>
        <a-form-item label="类型" name="category">
          <a-input v-model:value="searchParams.category" placeholder="请输入类型" allow-clear style="width: 150px" />
        </a-form-item>
        <a-form-item label="标签" name="tags">
          <a-select v-model:value="searchParams.tags" mode="tags" placeholder="请输入标签" style="min-width: 180px"
            allow-clear />
        </a-form-item>
        <a-form-item label="审核状态" name="reviewStatus">
          <a-select v-model:value="searchParams.reviewStatus" :options="PIC_REVIEW_STATUS_OPTIONS" placeholder="请输入审核状态"
            style="min-width: 180px" allow-clear />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" html-type="submit">搜索</a-button>
        </a-form-item>
      </a-form>

      <!-- 图片表格 -->
      <a-table :columns="columns" :data-source="dataList" :pagination="pagination" @change="doTableChange"
        class="picture-table">
        <!-- 自定义列展示 -->
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'url'">
            <a-image :src="record.url" :width="80" />
          </template>
          <!-- 标签 -->
          <template v-else-if="column.dataIndex === 'tags'">
            <a-space wrap>
              <a-tag v-for="tag in JSON.parse(record.tags || '[]')" :key="tag">{{ tag }}</a-tag>
            </a-space>
          </template>
          <!-- 图片信息 -->
          <template v-else-if="column.dataIndex === 'picInfo'">
            <div class="pic-info">
              <div>格式：{{ record.picFormat || '-' }}</div>
              <div>宽度：{{ record.picWidth || '-' }}px</div>
              <div>高度：{{ record.picHeight || '-' }}px</div>
              <div>宽高比：{{ record.picScale || '-' }}</div>
              <div>大小：{{ record.picSize ? (record.picSize / 1024).toFixed(2) : '-' }}KB</div>
            </div>
          </template>
          <!-- 审核信息 -->
          <template v-else-if="column.dataIndex === 'reviewMessage'">
            <div class="pic-info">
              <!-- 显示审核状态，使用 PIC_REVIEW_STATUS_MAP 进行状态值到中文的转换 -->
              <div>审核状态：{{ PIC_REVIEW_STATUS_MAP[record.reviewStatus] }}</div>
              <!-- 显示审核信息 -->
              <div>审核信息：{{ record.reviewMessage || '-' }}</div>
              <!-- 显示审核人ID -->
              <div>审核人：{{ record.reviewerId || '-' }}</div>
            </div>
          </template>
          <!-- 创建时间 -->
          <template v-else-if="column.dataIndex === 'createTime'">
            {{ dayjs(record.createTime).format('YYYY-MM-DD HH:mm:ss') }}
          </template>
          <!-- 编辑时间 -->
          <template v-else-if="column.dataIndex === 'editTime'">
            {{ dayjs(record.editTime).format('YYYY-MM-DD HH:mm:ss') }}
          </template>
          <!-- 操作 -->
          <template v-else-if="column.key === 'action'">
            <a-space wrap>
              <!-- 审核通过按钮，仅当状态不是已通过时显示 -->
              <a-button v-if="record.reviewStatus !== PIC_REVIEW_STATUS_ENUM.PASS" type="link"
                @click="showReviewModal(record, PIC_REVIEW_STATUS_ENUM.PASS)">
                通过
              </a-button>

              <!-- 审核拒绝按钮，仅当状态不是已拒绝时显示 -->
              <Popconfirm v-if="record.reviewStatus !== PIC_REVIEW_STATUS_ENUM.REJECT" title="确定要拒绝该图片吗？"
                description="拒绝后将不可恢复" @confirm="showReviewModal(record, PIC_REVIEW_STATUS_ENUM.REJECT)" ok-text="确定"
                cancel-text="取消">
                <a-button type="link" danger>
                  拒绝
                </a-button>
              </Popconfirm>
              <a-button type="link" :href="`/add_picture?id=${record.id}`" target="_blank">编辑</a-button>
              <Popconfirm title="确定要删除该图片吗？" description="删除后将不可恢复" @confirm="doDelete(record.id)" ok-text="确定"
                cancel-text="取消">
                <a-button type="link" danger>
                  删除
                </a-button>
              </Popconfirm>

            </a-space>
          </template>
        </template>
      </a-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { listPictureByPage, deletePicture, doReviewPicture, refreshPictureCache } from '@/API/tupianguanli'
import { message, Modal, Popconfirm } from 'ant-design-vue'
import { PIC_REVIEW_STATUS_ENUM, PIC_REVIEW_STATUS_MAP, PIC_REVIEW_STATUS_OPTIONS } from '@/constant/picture'
import dayjs from 'dayjs'

// 数据
const dataList = ref([])
const total = ref(0)

// 审核模态框
const reviewModalVisible = ref(false)
const reviewModalTitle = ref('')
const reviewForm = reactive({
  reviewMessage: ''
})
const reviewPlaceholder = ref('')
const currentReviewRecord = ref(null)
const currentReviewStatus = ref(null)

// 搜索条件
const searchParams = reactive<API.PictureQueryRequest>({
  current: 1,
  pageSize: 10,
  sortField: 'createTime',
  sortOrder: 'descend',
  searchText: '',
  category: '',
  tags: [],
  reviewStatus: undefined
})

// 列定义
const columns = [
  {
    title: 'id',
    dataIndex: 'id',
    width: 80,
  },
  {
    title: '图片',
    dataIndex: 'url',
    width: 120,
  },
  {
    title: '名称',
    dataIndex: 'name',
    width: 180,
  },
  {
    title: '简介',
    dataIndex: 'introduction',
    ellipsis: true,
    width: 120,
    tooltip: true,
  },
  {
    title: '类型',
    dataIndex: 'category',
    width: 80,
  },
  {
    title: '标签',
    dataIndex: 'tags',
    width: 100,
  },
  {
    title: '图片信息',
    dataIndex: 'picInfo',
    width: 160,
  },
  {
    title: '用户 id',
    dataIndex: 'userId',
    width: 100,
  },
  {
    title: '审核信息',
    dataIndex: 'reviewMessage',
    width: 200,
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    width: 120,
  },
  {
    title: '编辑时间',
    dataIndex: 'editTime',
    width: 120,
  },
  {
    title: '操作',
    key: 'action',
    width: 150,
    fixed: 'right',
  },
]

// 分页参数
const pagination = computed(() => {
  return {
    current: searchParams.current ?? 1,
    pageSize: searchParams.pageSize ?? 10,
    total: total.value,
    showSizeChanger: true,
    showTotal: (total) => `共 ${total} 条`,
  }
})

// 获取数据
const fetchData = async () => {
  try {
    const res = await listPictureByPage(searchParams)
    // const res = await listPictureVoByPageWithCache(searchParams)
    console.log('接口响应数据:', res)
    if (res.data.code === 0 && res.data.data) {
      console.log('数据列表:', res.data.data.records)
      console.log('总数:', res.data.data.total)
      dataList.value = res.data.data.records ?? []
      total.value = res.data.data.total ?? 0
    } else {
      console.error('获取数据失败，响应:', res)
      message.error('获取数据失败，' + res.data.message)
    }
  } catch (error) {
    console.error('获取数据失败:', error)
    message.error('获取数据失败，网络错误或服务器无响应')
  }
}

// 搜索
const doSearch = () => {
  // 重置搜索条件
  searchParams.current = 1
  fetchData()
}

// 表格变化处理
const doTableChange = (page: any) => {
  searchParams.current = page.current
  searchParams.pageSize = page.pageSize
  fetchData()
}
/**
 * 显示审核模态框
 * @param record 图片记录对象
 * @param reviewStatus 审核状态（PASS 或 REJECT）
 */
const showReviewModal = (record: API.Picture, reviewStatus: number) => {
  currentReviewRecord.value = record
  currentReviewStatus.value = reviewStatus
  reviewModalTitle.value = reviewStatus === PIC_REVIEW_STATUS_ENUM.PASS ? '审核通过' : '审核拒绝'
  reviewPlaceholder.value = reviewStatus === PIC_REVIEW_STATUS_ENUM.PASS ? '管理员操作通过' : '管理员操作拒绝'
  reviewForm.reviewMessage = ''
  reviewModalVisible.value = true
}

/**
 * 提交审核
 */
const handleReviewSubmit = async () => {
  if (!currentReviewRecord.value || currentReviewStatus.value === null) return

  // 调用后端审核接口
  const res = await doReviewPicture({
    id: currentReviewRecord.value.id,           // 图片ID
    reviewStatus: currentReviewStatus.value,     // 审核状态
    reviewMessage: reviewForm.reviewMessage,     // 审核信息
  })

  // 处理接口响应
  if (res.data.code === 0) {
    // 审核成功，显示成功提示
    message.success('审核操作成功')
    // 关闭模态框
    reviewModalVisible.value = false
    // 重新获取列表，刷新数据
    fetchData()
  } else {
    // 审核失败，显示错误提示
    message.error('审核操作失败，' + res.data.message)
  }
}

/**
 * 处理审核操作
 * @param record 图片记录对象
 * @param reviewStatus 审核状态（PASS 或 REJECT）
 */
const handleReview = async (record: API.Picture, reviewStatus: number) => {
  // 已迁移到 showReviewModal 函数
}

// 处理删除
const doDelete = async (id) => {
  try {
    const res = await deletePicture({ id })
    if (res.data.code === 0) {
      message.success('删除成功')
      fetchData()
    } else {
      message.error('删除失败，' + res.data.message)
    }
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败，网络错误或服务器无响应')
  }
}

// 处理刷新缓存
const handleRefreshCache = async () => {
  try {
    const res = await refreshPictureCache()
    if (res.data.code === 0) {
      message.success('缓存刷新成功')
      // 刷新数据列表
      fetchData()
    } else {
      message.error('缓存刷新失败，' + res.data.message)
    }
  } catch (error) {
    console.error('缓存刷新失败:', error)
    message.error('缓存刷新失败，网络错误或服务器无响应')
  }
}



// 页面加载时请求一次
onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.picture-manage-page {
  background-color: #f5f5f5;
  min-height: 100vh;
  padding: 20px;
  box-sizing: border-box;
}

.picture-manage-page .content-wrapper {
  margin: 20px auto 40px;
  width: 98%;
  max-width: 1600px;
  padding: 20px;
  box-sizing: border-box;
  background-color: white;
  border-radius: 8px;
  box-shadow: 0 2px 10px rgba(85, 61, 193, 0.1);
  min-height: calc(100vh - 100px);
  overflow-x: auto;
}

.picture-manage-page h2 {
  margin: 0;
  color: #333;
  font-size: 24px;
  font-weight: 600;
}

.picture-manage-page .picture-table {
  background-color: white;
  border-radius: 8px;
  overflow: hidden;
  width: 100%;
  min-width: 1200px;
}

/* 调整表格行高 */
.picture-manage-page .ant-table-tbody>tr>td {
  padding: 8px 12px;
  border-bottom: 1px solid #f0f0f0;
  vertical-align: top;
  line-height: 1.4;
}

/* 调整表头行高 */
.picture-manage-page .ant-table-thead>tr>th {
  padding: 10px 12px;
  background-color: #fafafa;
  color: #666;
  font-weight: 500;
  border-bottom: 1px solid #f0f0f0;
  white-space: nowrap;
}

/* 悬停效果 */
.picture-manage-page .ant-table-tbody>tr:hover>td {
  background-color: #f5f5f5;
}

/* 图片信息样式 */
.picture-manage-page .pic-info {
  font-size: 12px;
  color: #666;
  line-height: 1.4;
  margin: 0;
}

/* 搜索表单样式 */
.picture-manage-page .ant-form-inline {
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
</style>