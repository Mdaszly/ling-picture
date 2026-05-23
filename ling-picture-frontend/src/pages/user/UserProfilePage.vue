<template>
  <div class="user-profile-page">
    <div class="profile-container">
      <!-- 左侧个人信息卡片 -->
      <div class="profile-card">
        <div class="avatar-section">
          <div class="avatar-container">
            <a-avatar :src="userForm.userAvatar" size="128" class="user-avatar" />
            <div class="avatar-upload-overlay" @click="showAvatarUpload = true">
              <a-icon type="camera" />
              <span>更换头像</span>
            </div>
          </div>
          <h2 class="user-name">{{ userForm.userName }}</h2>
          <p class="user-role">{{ userForm.userRole === 'admin' ? '管理员' : '普通用户' }}</p>
        </div>

        <div class="profile-info">
          <div class="info-item">
            <span class="label">账号：</span>
            <span class="value">{{ userForm.userAccount }}</span>
          </div>
          <div class="info-item" v-if="userForm.userProfile">
            <span class="label">简介：</span>
            <span class="value">{{ userForm.userProfile }}</span>
          </div>
          <div class="info-item">
            <span class="label">注册时间：</span>
            <span class="value">{{ formatDate(userForm.createTime) }}</span>
          </div>
        </div>
      </div>

      <!-- 右侧编辑表单 -->
      <div class="edit-form">
        <h3>编辑个人信息</h3>
        <a-form :model="userForm" @finish="handleSubmit" layout="vertical">
          <a-form-item label="用户名">
            <a-input v-model:value="userForm.userName" placeholder="请输入用户名" />
          </a-form-item>

          <a-form-item label="个人简介">
            <a-textarea v-model:value="userForm.userProfile" placeholder="请输入个人简介" rows="4" />
          </a-form-item>

          <a-form-item>
            <a-button type="primary" html-type="submit" :loading="loading">保存修改</a-button>
          </a-form-item>
        </a-form>
      </div>
    </div>

    <!-- 头像上传弹窗 -->
    <a-modal v-model:visible="showAvatarUpload" title="更换头像" footer="">
      <div class="avatar-upload-modal">
        <a-upload :show-upload-list="false" :before-upload="beforeUpload" :custom-request="handleAvatarUpload">
          <div class="upload-area">
            <a-icon type="plus" class="upload-icon" />
            <p>点击或拖拽文件到此处上传</p>
            <p class="upload-hint">支持 JPG、PNG 格式，大小不超过 2MB</p>
          </div>
        </a-upload>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { updateUser } from '@/API/userController'
import { message } from 'ant-design-vue'

const loginUserStore = useLoginUserStore()
const showAvatarUpload = ref(false)
const loading = ref(false)

const userForm = ref<API.UserUpdateRequest>({
  id: 0,
  userName: '',
  userAccount: '',
  userAvatar: '',
  userProfile: '',
  userRole: '',
  createTime: ''
})

// 初始化用户信息
onMounted(() => {
  const loginUser = loginUserStore.loginUser
  if (loginUser) {
    userForm.value = {
      id: loginUser.id || 0,
      userName: loginUser.userName || '',
      userAccount: loginUser.userAccount || '',
      userAvatar: loginUser.userAvatar || '',
      userProfile: loginUser.userProfile || '',
      userRole: loginUser.userRole || '',
      createTime: loginUser.createTime || ''
    }
  }
})

// 格式化日期
const formatDate = (dateStr?: string) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

// 头像上传前验证
const beforeUpload = (file: File) => {
  const isJpgOrPng = file.type === 'image/jpeg' || file.type === 'image/png'
  if (!isJpgOrPng) {
    message.error('只能上传 JPG 或 PNG 格式的图片！')
    return false
  }
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isLt2M) {
    message.error('图片大小不能超过 2MB！')
    return false
  }
  return true
}

// 处理头像上传
const handleAvatarUpload = async (options: any) => {
  const { file, onSuccess, onError } = options
  try {
    // 创建FormData对象
    const formData = new FormData()
    formData.append('file', file)

    // 调用上传接口
    const response = await fetch('/api/test/upload', {
      method: 'POST',
      body: formData
    })

    const result = await response.json()
    if (result.code === 0 && result.data) {
      // 上传成功，使用返回的URL
      userForm.value.userAvatar = result.data
      onSuccess(result.data)
      message.success('头像上传成功！')
      showAvatarUpload.value = false
    } else {
      throw new Error(result.message || '上传失败')
    }
  } catch (error) {
    onError(error)
    message.error('头像上传失败！')
  }
}

// 提交表单
const handleSubmit = async () => {
  loading.value = true
  try {
    // 只提交需要更新的字段，避免默认值覆盖
    const updateData = {
      id: userForm.value.id,
      userName: userForm.value.userName,
      userProfile: userForm.value.userProfile,
      userAvatar: userForm.value.userAvatar
    }

    const res = await updateUser(updateData)
    if (res.data.code === 0) {
      message.success('个人信息更新成功！')
      // 更新登录用户信息
      loginUserStore.setLoginUser({
        ...loginUserStore.loginUser,
        ...updateData
      })
    } else {
      message.error('个人信息更新失败：' + res.data.message)
    }
  } catch (error) {
    message.error('个人信息更新失败！')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.user-profile-page {
  min-height: 100vh;
  background-color: #f5f5f5;
  padding: 40px 0;
}

.profile-container {
  max-width: 1000px;
  margin: 0 auto;
  display: flex;
  gap: 40px;
  padding: 0 20px;
}

.profile-card {
  flex: 0 0 300px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 30px;
  text-align: center;
}

.avatar-section {
  margin-bottom: 30px;
}

.avatar-container {
  position: relative;
  display: inline-block;
  margin-bottom: 20px;
}

.user-avatar {
  border: 4px solid #f0f0f0;
  transition: transform 0.3s ease;
}

.avatar-container:hover .user-avatar {
  transform: scale(1.05);
}

.avatar-upload-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: white;
  opacity: 0;
  transition: opacity 0.3s ease;
  cursor: pointer;
}

.avatar-container:hover .avatar-upload-overlay {
  opacity: 1;
}

.avatar-upload-overlay span {
  font-size: 12px;
  margin-top: 8px;
}

.user-name {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 8px;
}

.user-role {
  font-size: 14px;
  color: #666;
  margin-bottom: 20px;
}

.profile-info {
  text-align: left;
  border-top: 1px solid #f0f0f0;
  padding-top: 20px;
}

.info-item {
  margin-bottom: 12px;
  display: flex;
  align-items: flex-start;
}

.label {
  flex: 0 0 60px;
  font-weight: 500;
  color: #666;
}

.value {
  flex: 1;
  color: #333;
  word-break: break-word;
}

.edit-form {
  flex: 1;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 30px;
}

.edit-form h3 {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 24px;
  color: #333;
}

.avatar-upload-modal {
  padding: 20px;
}

.upload-area {
  border: 2px dashed #d9d9d9;
  border-radius: 8px;
  padding: 40px 20px;
  text-align: center;
  transition: border-color 0.3s ease;
}

.upload-area:hover {
  border-color: #1890ff;
}

.upload-icon {
  font-size: 48px;
  color: #999;
  margin-bottom: 16px;
}

.upload-hint {
  font-size: 12px;
  color: #999;
  margin-top: 8px;
}

@media (max-width: 768px) {
  .profile-container {
    flex-direction: column;
  }

  .profile-card {
    flex: none;
    width: 100%;
  }
}
</style>
