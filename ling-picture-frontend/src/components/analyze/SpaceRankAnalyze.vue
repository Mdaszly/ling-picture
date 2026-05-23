<template>
  <div class="space-rank-analyze">
    <a-card title="空间使用排行 TOP 10">
      <v-chart :option="options" style="height: 320px; max-width: 100%;" :loading="loading" />
    </a-card>
  </div>
</template>

<script setup lang="ts">
import VChart from 'vue-echarts'
import 'echarts'
import { computed, ref, watchEffect } from 'vue'
import { getSpaceRankAnalyze } from '@/API/spaceAnalyzeController'
import { message } from 'ant-design-vue'

interface Props {
  queryAll?: boolean
  queryPublic?: boolean
  spaceId?: number | string
}

const props = withDefaults(defineProps<Props>(), {
  queryAll: false,
  queryPublic: false,
})

const dataList = ref<API.Space[]>([])
const loading = ref(true)

const fetchData = async () => {
  loading.value = true
  const res = await getSpaceRankAnalyze({
    topN: 10,
  })
  if (res.data.code === 0 && res.data.data) {
    dataList.value = res.data.data ?? []
  } else {
    message.error('获取数据失败，' + res.data.message)
  }
  loading.value = false
}

watchEffect(() => {
  fetchData()
})

const options = computed(() => {
  const spaceNames = dataList.value.map((item) => item.spaceName)
  const sizeData = dataList.value.map((item) => (item.totalSize / (1024 * 1024)).toFixed(2))

  return {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: spaceNames },
    yAxis: { type: 'value', name: '使用大小 (MB)' },
    series: [
      {
        name: '空间使用大小',
        data: sizeData,
        type: 'bar',
      },
    ],
  }
})
</script>

<style scoped></style>
