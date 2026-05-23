<template>
  <div id="addPictureBatchPage">
    <div class="content-wrapper">
      <h2 style="margin-bottom: 16px">批量创建图片</h2>
      <a-form layout="vertical" :model="formData" @finish="handleSubmit">
        <a-form-item label="关键词" name="searchText">
          <a-input v-model:value="formData.searchText" placeholder="请输入关键词" />
        </a-form-item>
        <a-form-item label="抓取数量" name="count">
          <a-input-number v-model:value="formData.count" placeholder="请输入数量" style="min-width: 180px" :min="1" :max="30"
            allow-clear />
        </a-form-item>
        <a-form-item label="名称前缀" name="namePrefix">
          <a-input v-model:value="formData.namePrefix" placeholder="请输入名称前缀，会自动补充序号" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" html-type="submit" style="width: 100%" :loading="loading">
            执行任务
          </a-button>
        </a-form-item>
      </a-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { uploadPictureByBatch } from '@/API/tupianguanli'

const router = useRouter()

const formData = reactive({
  searchText: '',
  count: 10,
  namePrefix: ''
})

const loading = ref(false)

const handleSubmit = async (values: any) => {
  loading.value = true
  try {
    const res = await uploadPictureByBatch({
      ...formData,
    })
    if (res.data.code === 0 && res.data.data) {
      // 检查返回数据类型，确保正确显示数量
      let count = 0
      if (Array.isArray(res.data.data)) {
        count = res.data.data.length
      } else if (typeof res.data.data === 'number') {
        count = res.data.data
      } else {
        count = 1 // 默认为1
      }
      message.success(`创建成功，共 ${count} 条`)
      router.push({
        path: '/',
      })
    } else {
      message.error('创建失败，' + res.data.message)
    }
  } catch (error) {
    console.error('批量创建失败:', error)
    message.error('创建失败，网络错误或服务器无响应')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.content-wrapper {
  max-width: 600px;
  margin: 0 auto;
  padding: 24px;
  background-color: white;
  border-radius: 8px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  margin-top: 40px;
}

h2 {
  color: #333;
  font-size: 24px;
  font-weight: 600;
  margin-bottom: 24px;
}

.ant-form {
  width: 100%;
}

.ant-form-item {
  margin-bottom: 16px;
}

.ant-btn {
  margin-top: 8px;
}
</style>