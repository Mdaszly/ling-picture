<template>
  <div class="space-manage-page">
    <div class="content-wrapper">
      <!-- 标题和按钮 -->
      <a-row justify="space-between" align="middle" style="margin-bottom: 24px">
        <a-col>
          <h2>空间管理</h2>
        </a-col>
        <a-col>
          <a-space>
            <a-button type="primary" href="/add_space" target="_blank">+ 创建空间</a-button>
            <a-button type="primary" ghost href="/space_analyze?queryPublic=1" target="_blank">
              分析公共图库
            </a-button>
            <a-button type="primary" ghost href="/space_analyze?queryAll=1" target="_blank">
              分析全部空间
            </a-button>
          </a-space>
        </a-col>
      </a-row>

      <!-- 搜索表单 -->
      <a-form layout="inline" :model="searchParams" @finish="doSearch" style="margin-bottom: 24px">
        <a-form-item label="空间名称" name="spaceName">
          <a-input v-model:value="searchParams.spaceName" placeholder="请输入空间名称" allow-clear style="width: 200px" />
        </a-form-item>
        <a-form-item label="空间级别" name="spaceLevel">
          <a-select v-model:value="searchParams.spaceLevel" :options="SPACE_LEVEL_OPTIONS" placeholder="请选择空间级别"
            style="min-width: 150px" allow-clear />
        </a-form-item>
        <a-form-item label="空间类别" name="spaceType">
          <a-select v-model:value="searchParams.spaceType" :options="SPACE_TYPE_OPTIONS" placeholder="请选择空间类别"
            style="min-width: 150px" allow-clear />
        </a-form-item>
        <a-form-item label="用户ID" name="userId">
          <a-input v-model:value="searchParams.userId" placeholder="请输入用户ID" allow-clear style="width: 150px" />
        </a-form-item>
        <a-form-item>
          <a-space wrap>
            <a-button type="primary" html-type="submit">搜索</a-button>
          </a-space>
        </a-form-item>
      </a-form>

      <!-- 空间表格 -->
      <a-table :columns="columns" :data-source="dataList" :pagination="pagination" @change="doTableChange"
        class="space-table">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'spaceLevel'">
            <div>{{ SPACE_LEVEL_MAP[record.spaceLevel] }}</div>
          </template>
          <template v-if="column.key === 'spaceType'">
            <a-tag>{{ SPACE_TYPE_MAP[record.spaceType] }}</a-tag>
          </template>
          <template v-if="column.key === 'spaceUseInfo'">
            <div>大小：{{ formatSize(record.totalSize) }} / {{ formatSize(record.maxSize) }}</div>
            <div>数量：{{ record.totalCount }} / {{ record.maxCount }}</div>
          </template>
          <template v-if="column.key === 'createTime'">
            {{ dayjs(record.createTime).format('YYYY-MM-DD HH:mm:ss') }}
          </template>
          <template v-if="column.key === 'editTime'">
            {{ dayjs(record.editTime).format('YYYY-MM-DD HH:mm:ss') }}
          </template>
          <template v-if="column.key === 'action'">
            <a-space wrap>
              <a-button type="link" :href="`/space_analyze?spaceId=${record.id}`" target="_blank">
                分析
              </a-button>
              <a-button type="link" :href="`/add_space?id=${record.id}`" target="_blank">
                编辑
              </a-button>
              <a-popconfirm title="确定要删除该空间吗？" @confirm="doDelete(record.id)" ok-text="确定"
                cancel-text="取消">
                <a-button type="link" danger>
                  删除
                </a-button>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { listSpaceByPage, deleteSpace } from '@/API/kongjianguanli'
import { message, Popconfirm } from 'ant-design-vue'
import { SPACE_LEVEL_OPTIONS, SPACE_LEVEL_MAP, SPACE_TYPE_OPTIONS, SPACE_TYPE_MAP } from '@/constant/space'
import dayjs from 'dayjs'

const formatSize = (bytes: number = 0) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const dataList = ref([])
const total = ref(0)

const searchParams = reactive<API.SpaceQueryRequest>({
  current: 1,
  pageSize: 10,
  sortField: 'createTime',
  sortOrder: 'descend',
  spaceName: '',
  spaceLevel: undefined,
  spaceType: undefined,
  userId: undefined
})

const columns = [
  {
    title: 'id',
    dataIndex: 'id',
    width: 80,
  },
  {
    title: '空间名称',
    dataIndex: 'spaceName',
    width: 180,
  },
  {
    title: '空间级别',
    dataIndex: 'spaceLevel',
    key: 'spaceLevel',
    width: 100,
  },
  {
    title: '空间类别',
    dataIndex: 'spaceType',
    key: 'spaceType',
    width: 100,
  },
  {
    title: '使用情况',
    dataIndex: 'spaceUseInfo',
    key: 'spaceUseInfo',
    width: 160,
  },
  {
    title: '用户 id',
    dataIndex: 'userId',
    width: 100,
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    key: 'createTime',
    width: 160,
  },
  {
    title: '编辑时间',
    dataIndex: 'editTime',
    key: 'editTime',
    width: 160,
  },
  {
    title: '操作',
    key: 'action',
    width: 180,
    fixed: 'right',
  },
]

const pagination = computed(() => {
  return {
    current: searchParams.current ?? 1,
    pageSize: searchParams.pageSize ?? 10,
    total: total.value,
    showSizeChanger: true,
    showTotal: (total) => `共 ${total} 条`,
  }
})

const fetchData = async () => {
  try {
    const res = await listSpaceByPage(searchParams)
    if (res.data && res.data.code === 0) {
      if (res.data.data) {
        const records = res.data.data.records ?? res.data.data.list ?? []
        dataList.value = records
        total.value = Number(res.data.data.total) || 0
      } else {
        dataList.value = []
        total.value = 0
      }
    } else {
      message.error('获取数据失败，' + (res.data?.message || '未知错误'))
      dataList.value = []
      total.value = 0
    }
  } catch (error) {
    console.error('获取数据失败:', error)
    message.error('获取数据失败，网络错误或服务器无响应')
    dataList.value = []
    total.value = 0
  }
}

const doSearch = () => {
  searchParams.current = 1
  fetchData()
}

const doTableChange = (page: any) => {
  searchParams.current = page.current
  searchParams.pageSize = page.pageSize
  fetchData()
}

const doDelete = async (id: number) => {
  try {
    const res = await deleteSpace({ id })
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

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.space-manage-page {
  background-color: #f5f5f5;
  min-height: 100vh;
  padding: 20px;
  box-sizing: border-box;
}

.space-manage-page .content-wrapper {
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

.space-manage-page h2 {
  margin: 0;
  color: #333;
  font-size: 24px;
  font-weight: 600;
}

.space-manage-page .space-table {
  background-color: white;
  border-radius: 8px;
  overflow: hidden;
  width: 100%;
}

.space-manage-page .ant-table-tbody>tr>td {
  padding: 8px 12px;
  border-bottom: 1px solid #f0f0f0;
  vertical-align: middle;
  line-height: 1.4;
}

.space-manage-page .ant-table-thead>tr>th {
  padding: 10px 12px;
  background-color: #fafafa;
  color: #666;
  font-weight: 500;
  border-bottom: 1px solid #f0f0f0;
  white-space: nowrap;
}

.space-manage-page .ant-table-tbody>tr:hover>td {
  background-color: #f5f5f5;
}
</style>
