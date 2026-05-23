<template>
  <div id="addPicturePage">
    <div class="content-wrapper">
      <h2 style="margin-bottom: 16px">{{ (props.id || route.query?.id) ? '修改图片' : '创建图片' }}</h2>
      <a-tabs v-model:activeKey="uploadType">
        <a-tab-pane key="file" tab="文件上传">
          <PictureUpload :picture="picture" :onSuccess="onSuccess" :space-id="spaceId" />
        </a-tab-pane>
        <a-tab-pane key="url" tab="URL 上传" force-render>
          <UrlPictureUpload :picture="picture" :onSuccess="onSuccess" :space-id="spaceId" />
        </a-tab-pane>
      </a-tabs>
      <a-typography-paragraph v-if="spaceId" type="secondary">
        保存至空间：<a :href="`/space/${spaceId}`" target="_blank">{{ spaceId }}</a>
      </a-typography-paragraph>

      <a-form v-if="picture" layout="vertical" :model="pictureForm" @finish="handleSubmit">
        <a-form-item label="名称" name="name">
          <a-input v-model:value="pictureForm.name" placeholder="请输入名称" />
        </a-form-item>
        <a-form-item label="简介" name="introduction">
          <a-textarea v-model:value="pictureForm.introduction" placeholder="请输入简介" :rows="2" autoSize allowClear />
        </a-form-item>
        <a-form-item label="分类" name="category">
          <a-auto-complete v-model:value="pictureForm.category" :options="categoryOptions" placeholder="请输入分类"
            allowClear />
        </a-form-item>
        <a-form-item label="标签" name="tags">
          <a-select v-model:value="pictureForm.tags" :options="tagOptions" mode="tags" placeholder="请输入标签" allowClear />
        </a-form-item>
        <a-form-item>
          <a-space style="width: 100%">
            <a-button type="primary" html-type="submit" style="flex: 1" :loading="submitLoading">{{ (props.id ||
              route.query?.id) ? '修改' : '创建'
            }}</a-button>
            <a-button type="default" style="flex: 1" @click="doAiRecognize" :loading="aiLoading">
              AI生成内容
            </a-button>
            <a-button type="default" style="flex: 1" @click="handleCancel">
              取消
            </a-button>
          </a-space>
        </a-form-item>
      </a-form>
      <ImageOutPainting ref="imageOutPaintingRef" :picture="picture" :spaceId="spaceId"
        :onSuccess="onImageOutPaintingSuccess" />
      <ImageCropper ref="imageCropperRef" :visible="imageCropperVisible"
        @update:visible="(value) => imageCropperVisible = value" :imageUrl="picture?.url" :pictureId="picture?.id"
        :spaceId="spaceId" :space="space" :picture="picture" :onSuccess="onCropSuccess" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed, watchEffect } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import PictureUpload from "@/components/PictureUpload.vue"
import UrlPictureUpload from "@/components/UrlPictureUpload.vue"
import ImageOutPainting from "@/components/ImageOutPainting.vue"
import ImageCropper from "@/components/ImageCropper.vue"
import { editPicture, listPictureTagCategory, byId, aiRecognizePicture, applyAiResult, uploadPicture, uploadPictureByUrl } from '@/API/tupianguanli'
import { getSpaceVoById } from '@/API/kongjianguanli'
import PictureEditWebSocket from '@/utils/pictureEditWebSocket'
const router = useRouter()
const route = useRoute()

// 定义 props 和 emit
const props = defineProps<{
  id?: string
  spaceId?: number
}>()

// 空间 id
const spaceId = computed(() => {
  return props.spaceId || route.query?.spaceId
})

const emit = defineEmits<{
  (e: 'success'): void
  (e: 'cancel'): void
}>()

const picture = ref<API.PictureVO>()
const pictureForm = reactive<API.PictureEditRequest>({})
const aiLoading = ref(false)
const submitLoading = ref(false)
const uploadType = ref('file')

// AI 扩图弹窗引用
const imageOutPaintingRef = ref<any>(null)
// 图片编辑弹窗引用
const imageCropperRef = ref<any>(null)
const imageCropperVisible = ref(false)

// 分类和标签选项
const categoryOptions = ref<{ value: string; label: string }[]>([])
const tagOptions = ref<{ value: string; label: string }[]>([])

// 空间信息
const space = ref<any>(undefined)

// 获取空间信息
const fetchSpace = async () => {
  if (spaceId.value) {
    try {
      const res = await getSpaceVoById({
        id: spaceId.value
      })
      if (res.data.code === 0 && res.data.data) {
        space.value = res.data.data
      }
    } catch (error) {
      console.error('获取空间信息失败:', error)
    }
  }
}

// 图片上传成功回调
const onSuccess = (newPicture: API.PictureVO) => {
  picture.value = newPicture
  pictureForm.name = newPicture.name
}

// 处理取消
const handleCancel = () => {
  emit('cancel')
}

// 获取标签和分类选项
const getTagCategoryOptions = async () => {
  try {
    const res = await listPictureTagCategory()
    if (res.data.code === 0 && res.data.data) {
      // 转换成下拉选项组件接受的格式
      tagOptions.value = (res.data.data.tagList ?? []).map((data: string) => {
        return {
          value: data,
          label: data,
        }
      })
      categoryOptions.value = (res.data.data.categoryList ?? []).map((data: string) => {
        return {
          value: data,
          label: data,
        }
      })
    } else {
      message.error('加载选项失败，' + res.data.message)
    }
  } catch (error) {
    console.error('加载选项失败:', error)
    message.error('加载选项失败，网络错误或服务器无响应')
  }
}

// 获取旧数据
const getOldPicture = async () => {
  // 获取数据
  const id = props.id || route.query?.id
  console.log('获取图片ID:', id)
  if (id) {
    try {
      const res = await byId({
        id: id,
      })
      console.log('获取图片数据响应:', res)
      if (res.data.code === 0 && res.data.data) {
        const data = res.data.data
        console.log('获取到图片数据:', data)
        picture.value = data
        pictureForm.name = data.name
        pictureForm.introduction = data.introduction
        pictureForm.category = data.category
        pictureForm.tags = data.tags
      } else {
        console.error('获取图片数据失败:', res.data.message)
        message.error('获取图片数据失败: ' + res.data.message)
      }
    } catch (error) {
      console.error('获取图片数据失败:', error)
      message.error('获取图片数据失败')
    }
  }
}

// 提交表单
const handleSubmit = async (values: any) => {
  submitLoading.value = true
  try {
    const pictureId = picture.value?.id
    if (!pictureId) {
      message.error('请先上传图片')
      return
    }
    const res = await editPicture({
      id: pictureId,
      spaceId: spaceId.value,
      ...values,
    })
    if (res.data.code === 0 && res.data.data) {
      message.success((props.id || route.query?.id) ? '修改成功' : '创建成功')
      // 检查是否需要协同编辑
      const isCollaborative = route.query?.collaborative === 'true'
      if (isCollaborative && !props.id && !route.query?.id) {
        // 新建图片且需要协同编辑，跳转到协同编辑页面
        setTimeout(() => {
          window.open(`/picture_detail/${pictureId}?collaborative=true`, '_blank')
        }, 1000)
      }
      // 触发成功事件
      emit('success')
    } else {
      message.error(((props.id || route.query?.id) ? '修改' : '创建') + '失败，' + res.data.message)
    }
  } catch (error) {
    console.error(((props.id || route.query?.id) ? '修改' : '创建') + '失败:', error)
    message.error(((props.id || route.query?.id) ? '修改' : '创建') + '失败，网络错误或服务器无响应')
  } finally {
    submitLoading.value = false
  }
}

// AI识别图片
const doAiRecognize = async () => {
  if (!picture.value?.id) {
    message.error('请先上传图片')
    return
  }
  aiLoading.value = true
  try {
    const res = await aiRecognizePicture({
      pictureId: picture.value.id
    })
    if (res.data.code === 0 && res.data.data) {
      const aiResult = res.data.data
      // 填充AI生成的内容
      if (aiResult.introduction) {
        pictureForm.introduction = aiResult.introduction
      }
      if (aiResult.category) {
        pictureForm.category = aiResult.category
      }
      if (aiResult.tags) {
        pictureForm.tags = aiResult.tags
      }
      message.success('AI生成内容成功')
    } else {
      message.error('AI生成内容失败，' + res.data.message)
    }
  } catch (error) {
    console.error('AI生成内容失败:', error)
    message.error('AI生成内容失败，网络错误或服务器无响应')
  } finally {
    aiLoading.value = false
  }
}

// AI 扩图
const doImagePainting = () => {
  if (imageOutPaintingRef.value) {
    imageOutPaintingRef.value.openModal()
  }
}

// 扩图成功事件
const onImageOutPaintingSuccess = (newPicture: API.PictureVO) => {
  picture.value = newPicture
  pictureForm.name = newPicture.name
}

// 编辑图片
const doEditPicture = () => {
  imageCropperVisible.value = true
}

// 编辑成功事件
const onCropSuccess = (newPicture: API.PictureVO) => {
  picture.value = newPicture
  pictureForm.name = newPicture.name
}

// 监听空间ID变化，获取空间信息
watchEffect(() => {
  fetchSpace()
})

// 页面加载时获取分类和标签选项
onMounted(() => {
  console.log('页面加载，开始获取数据')
  getTagCategoryOptions()
  getOldPicture()
  fetchSpace()
})
</script>

<style>
/* 全局样式，确保覆盖所有样式 */
#addPicturePage {
  background-color: #f5f5f5 !important;
  background: linear-gradient(135deg, #f9f9fa 0%, #ffffff 100%) !important;
  padding: 10px;
  box-sizing: border-box;
}

#addPicturePage .content-wrapper {
  margin: 40px auto 40px !important;
  width: 80% !important;
  max-width: 1200px !important;
  padding: 24px !important;
  box-sizing: border-box !important;
  background-color: white !important;
  border-radius: 8px !important;
  box-shadow: 0 2px 10px rgba(85, 61, 193, 0.1) !important;
}

#addPicturePage h2 {
  margin-bottom: 12px !important;
  color: #333 !important;
  font-size: 18px !important;
  font-weight: 600 !important;
  text-align: center;
}

#addPicturePage .ant-form {
  margin-top: 12px !important;
}

#addPicturePage .ant-form-item {
  margin-bottom: 10px !important;
}

#addPicturePage .ant-btn {
  margin-top: 4px !important;
  transition: all 0.2s ease;
  border-radius: 6px;
}

#addPicturePage .ant-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.2);
}

#addPicturePage .ant-btn:active {
  transform: translateY(0) scale(0.96);
}

#addPicturePage .ant-btn-primary {
  transition: all 0.3s ease;
}

#addPicturePage .ant-btn-primary:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.3);
}
</style>