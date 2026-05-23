<template>
  <a-modal 
    v-model:visible="visible" 
    title="分享图片" 
    :footer="false" 
    @cancel="closeModal"
    :mask="true"
    :maskClosable="true"
    :transition-name="'zoom'"
    :centered="true"
  >
    <div class="share-modal-content">
      <h4 class="share-title">复制分享链接</h4>
      <a-typography-link 
        copyable 
        @copy="handleCopySuccess"
      >
        {{ link }}
      </a-typography-link>
      <div style="margin-bottom: 16px" />
      <h4 class="share-title">手机扫码查看</h4>
      <div class="qrcode-container">
        <a-qrcode :value="link" />
      </div>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { defineProps, ref, withDefaults, defineExpose } from 'vue'
import { message } from 'ant-design-vue'

interface Props {
  title?: string
  link?: string
}

const props = withDefaults(defineProps<Props>(), {
  title: () => '分享',
  link: () => '',
})

const visible = ref(false)

const openModal = () => {
  visible.value = true
}

const closeModal = () => {
  visible.value = false
}

const handleCopySuccess = () => {
  message.success('链接已复制到剪贴板')
}

defineExpose({
  openModal,
})
</script>

<style scoped>
.share-modal-content {
  padding: 8px 0;
}

.share-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #333;
  animation: fadeIn 0.3s ease;
}

.qrcode-container {
  display: flex;
  justify-content: center;
  margin-top: 8px;
  animation: zoomIn 0.4s ease;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes zoomIn {
  from {
    opacity: 0;
    transform: scale(0.8);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}
</style>