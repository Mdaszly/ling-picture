import { defineStore } from 'pinia'
import { ref } from 'vue'
import { listMyTeamSpace } from '@/API/spaceUserController'
import { message } from 'ant-design-vue'

/** 侧栏「我的团队」列表，创建团队空间后需调用 refresh */
export const useTeamSpaceStore = defineStore('teamSpace', () => {
  const teamSpaceList = ref<API.SpaceUserVO[]>([])
  const loading = ref(false)

  async function fetchTeamSpaceList() {
    loading.value = true
    try {
      const res = await listMyTeamSpace()
      if (res.data.code === 0 && res.data.data) {
        teamSpaceList.value = res.data.data
      } else {
        teamSpaceList.value = []
        if (res.data.message) {
          message.error('加载团队空间失败：' + res.data.message)
        }
      }
    } catch (error) {
      console.error('加载团队空间失败:', error)
      teamSpaceList.value = []
      message.error('加载团队空间失败，请检查网络连接')
    } finally {
      loading.value = false
    }
  }

  function clearTeamSpaceList() {
    teamSpaceList.value = []
  }

  return { teamSpaceList, loading, fetchTeamSpaceList, clearTeamSpaceList }
})
