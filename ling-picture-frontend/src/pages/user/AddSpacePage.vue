<template>
  <div class="add-space-page">
    <div class="content-wrapper">
      <h2>{{ isEdit ? '编辑空间' : '创建空间' }}</h2>

      <a-form :model="formData" @finish="handleSubmit" style="margin-top: 24px">
        <!-- 空间名称 -->
        <a-form-item label="空间名称" name="spaceName" :rules="[{ required: true, message: '请输入空间名称' }]">
          <a-input v-model:value="formData.spaceName" placeholder="请输入空间名称" style="width: 400px" />
        </a-form-item>

        <!-- 空间级别 -->
        <a-form-item label="空间级别" name="spaceLevel" :rules="[{ required: true, message: '请选择空间级别' }]">
          <a-select v-model:value="formData.spaceLevel" :options="spaceLevelOptions" style="width: 400px" />
        </a-form-item>

        <!-- 空间级别介绍 -->
        <a-form-item>
          <div class="space-level-intro">
            <h3>空间级别介绍</h3>
            <p class="note">目前仅支持开通普通版；如需开通高级空间，请联系 <a href="tel:6666666666">666-6666-6666</a></p>

            <div class="level-comparison">
              <h4>各等级区别和权益</h4>

              <div class="level-card common">
                <h5>普通版</h5>
                <ul>
                  <li>存储空间：1GB</li>
                  <li>上传限制：5MB/文件</li>
                  <li>并发数：10</li>
                  <li>支持格式：常见图片格式</li>
                  <li>基础技术支持</li>
                </ul>
              </div>

              <div class="level-card professional">
                <h5>专业版</h5>
                <ul>
                  <li>存储空间：10GB</li>
                  <li>上传限制：20MB/文件</li>
                  <li>并发数：50</li>
                  <li>支持格式：全部图片格式</li>
                  <li>优先技术支持</li>
                  <li>高级功能</li>
                </ul>
              </div>

              <div class="level-card flagship">
                <h5>旗舰版</h5>
                <ul>
                  <li>存储空间：100GB</li>
                  <li>上传限制：100MB/文件</li>
                  <li>并发数：200</li>
                  <li>支持格式：全部格式</li>
                  <li>7×24小时技术支持</li>
                  <li>所有高级功能</li>
                  <li>定制化服务</li>
                </ul>
              </div>
            </div>
          </div>
        </a-form-item>

        <!-- 操作按钮 -->
        <a-form-item>
          <a-button type="primary" html-type="submit" :loading="loading">{{ isEdit ? '保存修改' : '创建空间' }}</a-button>
          <a-button style="margin-left: 8px" href="/admin/spaceManage">取消</a-button>
        </a-form-item>
      </a-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { addSpace, getSpaceById, editSpace } from '@/API/kongjianguanli'
import { message } from 'ant-design-vue'
import { SPACE_LEVEL_OPTIONS, SPACE_TYPE_ENUM } from '@/constant/space'
import { useTeamSpaceStore } from '@/stores/useTeamSpaceStore'

const route = useRoute()
const router = useRouter()
const teamSpaceStore = useTeamSpaceStore()
const loading = ref(false)
const isEdit = ref(false)

// 从路由读取空间类型：0=私有空间，1=团队空间（侧栏「创建团队」会带 ?type=1）
const resolveSpaceType = (): number => {
  const typeParam = route.query.type
  const type = Number(Array.isArray(typeParam) ? typeParam[0] : typeParam)
  return type === SPACE_TYPE_ENUM.TEAM ? SPACE_TYPE_ENUM.TEAM : SPACE_TYPE_ENUM.PRIVATE
}

// 表单数据
const formData = reactive({
  spaceName: '',
  spaceLevel: 0, // 默认普通版
  spaceType: resolveSpaceType(),
})

// 空间级别选项
const spaceLevelOptions = SPACE_LEVEL_OPTIONS

// 获取空间详情（编辑模式）
const fetchSpaceDetail = async () => {
  const id = route.query.id
  console.log('编辑模式，空间ID:', id)
  if (id) {
    isEdit.value = true
    loading.value = true
    try {
      const res = await getSpaceById({ id: Number(id) })
      console.log('获取空间详情返回:', res)
      if (res && res.data && res.data.code === 0 && res.data.data) {
        const space = res.data.data
        formData.spaceName = space.spaceName || ''
        formData.spaceLevel = space.spaceLevel ?? 0
        formData.spaceType = space.spaceType ?? SPACE_TYPE_ENUM.PRIVATE
      } else {
        const errorMessage = res?.data?.message || '获取空间详情失败'
        message.error(errorMessage)
        console.error('获取空间详情失败:', res)
      }
    } catch (error) {
      console.error('获取空间详情失败:', error)
      message.error('获取空间详情失败，网络错误或服务器无响应')
    } finally {
      loading.value = false
    }
  }
}

// 提交表单
const handleSubmit = async () => {
  loading.value = true
  try {
    console.log('表单数据:', formData)
    let res
    if (isEdit.value) {
      // 编辑空间
      res = await editSpace({
        id: Number(route.query.id),
        spaceName: formData.spaceName,
        spaceLevel: formData.spaceLevel,
        spaceType: formData.spaceType,
      })
    } else {
      // 创建空间
      res = await addSpace({
        spaceName: formData.spaceName,
        spaceLevel: formData.spaceLevel,
        spaceType: formData.spaceType,
      })
    }

    console.log('API 返回数据:', res)

    if (res && res.data && res.data.code === 0) {
      message.success(isEdit.value ? '修改成功' : '创建成功')
      await teamSpaceStore.fetchTeamSpaceList()
      const newSpaceId = res.data.data
      setTimeout(() => {
        if (!isEdit.value && formData.spaceType === SPACE_TYPE_ENUM.TEAM && newSpaceId) {
          router.push(`/space/${newSpaceId}`)
        } else if (isEdit.value) {
          router.push('/admin/spaceManage')
        } else {
          router.push('/my_space')
        }
      }, 500)
    } else {
      const errorMessage = res?.data?.message || (isEdit.value ? '修改失败' : '创建失败')
      message.error(errorMessage)
      console.error('操作失败:', res)
    }
  } catch (error) {
    console.error('操作失败:', error)
    message.error('操作失败，网络错误或服务器无响应')
  } finally {
    loading.value = false
  }
}

// 页面加载
onMounted(() => {
  fetchSpaceDetail()
})
</script>

<style scoped>
.add-space-page {
  background-color: #f5f5f5;
  min-height: 100vh;
  padding: 20px;
  box-sizing: border-box;
}

.add-space-page .content-wrapper {
  margin: 20px auto 40px;
  width: 98%;
  max-width: 800px;
  padding: 20px;
  box-sizing: border-box;
  background-color: white;
  border-radius: 8px;
  box-shadow: 0 2px 10px rgba(85, 61, 193, 0.1);
  min-height: calc(100vh - 100px);
}

.add-space-page h2 {
  margin: 0 0 24px 0;
  color: #333;
  font-size: 24px;
  font-weight: 600;
}

/* 空间级别介绍 */
.space-level-intro {
  background-color: #f9f9f9;
  padding: 20px;
  border-radius: 8px;
  margin-top: 16px;
}

.space-level-intro h3 {
  margin: 0 0 16px 0;
  color: #333;
  font-size: 18px;
  font-weight: 600;
}

.space-level-intro .note {
  margin: 0 0 24px 0;
  color: #666;
  line-height: 1.5;
}

.space-level-intro .note a {
  color: #1890ff;
  text-decoration: none;
}

.space-level-intro .note a:hover {
  text-decoration: underline;
}

/* 等级对比 */
.level-comparison h4 {
  margin: 0 0 16px 0;
  color: #333;
  font-size: 16px;
  font-weight: 500;
}

.level-card {
  background-color: white;
  border: 1px solid #e8e8e8;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 12px;
  transition: all 0.3s ease;
}

.level-card:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  border-color: #1890ff;
}

.level-card h5 {
  margin: 0 0 12px 0;
  font-size: 16px;
  font-weight: 600;
}

.level-card.common h5 {
  color: #52c41a;
}

.level-card.professional h5 {
  color: #faad14;
}

.level-card.flagship h5 {
  color: #1890ff;
}

.level-card ul {
  margin: 0;
  padding-left: 20px;
  color: #666;
  line-height: 1.5;
}

.level-card li {
  margin-bottom: 4px;
}

/* 表单样式 */
.add-space-page .ant-form-item {
  margin-bottom: 16px;
}

.add-space-page .ant-form-item-label {
  font-weight: 500;
}

/* 按钮样式 */
.add-space-page .ant-btn-primary {
  margin-right: 8px;
}
</style>