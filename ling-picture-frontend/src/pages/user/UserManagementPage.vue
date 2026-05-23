<template>
  <div class="user-management-page">
    <div class="content-wrapper">
      <h1>用户管理</h1>

      <!-- 搜索和筛选区域 -->
      <div class="search-area">
        <a-input v-model:value="searchParams.userAccount" placeholder="请输入账号"
          style="width: 200px; margin-right: 16px" />
        <a-input v-model:value="searchParams.userName" placeholder="请输入用户名" style="width: 200px; margin-right: 16px" />
        <a-button type="primary" @click="fetchData">搜索</a-button>
      </div>

      <!-- 用户表格 -->
      <a-table :columns="columns" :data-source="dataList" :pagination="pagination" @change="doTableChange"
        class="user-table">
        <!-- 头像列自定义 -->
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'userAvatar'">
            <a-avatar :src="record.userAvatar" style="background-color: #1890ff; color: white;" />
          </template>
          <template v-else-if="column.key === 'action'">
            <a-button type="link" @click="handleEdit(record)">编辑</a-button>
            <a-button type="link" danger @click="handleDelete(record.id)">删除</a-button>
          </template>
        </template>
      </a-table>

      <!-- 编辑对话框 -->
      <a-modal v-model:visible="editModalVisible" title="编辑用户" @ok="handleEditSubmit"
        @cancel="editModalVisible = false">
        <a-form :model="editForm" layout="vertical">
          <a-form-item label="账号">
            <a-input v-model:value="editForm.userAccount" :disabled="!isAdmin" />
          </a-form-item>
          <a-form-item label="用户名">
            <a-input v-model:value="editForm.userName" />
          </a-form-item>
          <a-form-item label="头像">
            <a-input v-model:value="editForm.userAvatar" />
          </a-form-item>
          <a-form-item label="简介">
            <a-input-textarea v-model:value="editForm.userProfile" />
          </a-form-item>
          <a-form-item label="用户角色">
            <a-select v-model:value="editForm.userRole">
              <a-select-option value="user">普通用户</a-select-option>
              <a-select-option value="admin">管理员</a-select-option>
            </a-select>
          </a-form-item>
        </a-form>
      </a-modal>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { listUserVoByPage, updateUser, deleteUser } from '@/API/userController'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'

const loginUserStore = useLoginUserStore()

// 数据
const dataList = ref([])
const total = ref(0)

// 搜索条件
const searchParams = reactive<API.UserQueryRequest>({
  current: 1,
  pageSize: 10,
  userAccount: '',
  userName: ''
})

// 编辑对话框
const editModalVisible = ref(false)
const editForm = reactive({
  id: '',
  userAccount: '',
  userName: '',
  userAvatar: '',
  userProfile: '',
  userRole: ''
})

// 是否为管理员
const isAdmin = computed(() => {
  const loginUser = loginUserStore.loginUser
  return loginUser && loginUser.userRole === 'admin'
})

// 列定义
const columns = [
  {
    title: 'id',
    dataIndex: 'id',
    width: 180,
  },
  {
    title: '账号',
    dataIndex: 'userAccount',
  },
  {
    title: '用户名',
    dataIndex: 'userName',
  },
  {
    title: '头像',
    dataIndex: 'userAvatar',
  },
  {
    title: '简介',
    dataIndex: 'userProfile',
  },
  {
    title: '用户角色',
    dataIndex: 'userRole',
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
  },
  {
    title: '操作',
    key: 'action',
  },
]

// 获取数据
const fetchData = async () => {
  try {
    const res = await listUserVoByPage(searchParams)
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = res.data.data.total ?? 0
    } else {
      message.error('获取数据失败，' + res.data.message)
    }
  } catch (error) {
    console.error('获取数据失败:', error)
    message.error('获取数据失败，网络错误或服务器无响应')
  }
}

// 处理编辑
const handleEdit = (record) => {
  editForm.id = record.id
  editForm.userAccount = record.userAccount
  editForm.userName = record.userName
  editForm.userAvatar = record.userAvatar
  editForm.userProfile = record.userProfile
  editForm.userRole = record.userRole
  editModalVisible.value = true
}

// 处理编辑提交
const handleEditSubmit = async () => {
  try {
    const res = await updateUser(editForm)
    if (res.data.code === 0) {
      message.success('编辑成功')
      editModalVisible.value = false
      fetchData()
    } else {
      message.error('编辑失败，' + res.data.message)
    }
  } catch (error) {
    console.error('编辑失败:', error)
    message.error('编辑失败，网络错误或服务器无响应')
  }
}

// 处理删除
const handleDelete = async (id) => {
  try {
    const res = await deleteUser({ id })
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

// 表格变化处理
const doTableChange = (page: any) => {
  searchParams.current = page.current
  searchParams.pageSize = page.pageSize
  fetchData()
}

// 页面加载时请求一次
onMounted(() => {
  fetchData()
})
</script>

<style>
/* 全局样式，确保覆盖所有样式 */
.user-management-page {
  position: fixed !important;
  top: 0 !important;
  left: 0 !important;
  right: 0 !important;
  bottom: 0 !important;
  background-color: #f5f5f5 !important;
  background: linear-gradient(135deg, #f9f9fa 0%, #ffffff 100%) !important;
  z-index: 999 !important;
}

.user-management-page .content-wrapper {
  margin: 80px auto 40px !important;
  width: 95% !important;
  max-width: 2400px !important;
  padding: 32px !important;
  box-sizing: border-box !important;
  background-color: white !important;
  border-radius: 8px !important;
  box-shadow: 0 2px 10px rgba(85, 61, 193, 0.1) !important;
  min-height: calc(100vh - 160px) !important;
}

.user-management-page .search-area {
  margin-bottom: 24px !important;
}

.user-management-page .user-table {
  background-color: white !important;
  border-radius: 8px !important;
  overflow: hidden !important;
  width: 100% !important;
}

/* 调整表格行高 */
.user-management-page .ant-table-tbody>tr>td {
  padding: 16px !important;
  border-bottom: 1px solid #f0f0f0 !important;
}

/* 调整表头行高 */
.user-management-page .ant-table-thead>tr>th {
  padding: 12px 16px !important;
  background-color: #fafafa !important;
  color: #666 !important;
  font-weight: 500 !important;
  border-bottom: 1px solid #f0f0f0 !important;
}

/* 悬停效果 */
.user-management-page .ant-table-tbody>tr:hover>td {
  background-color: #f5f5f5 !important;
}
</style>