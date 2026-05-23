<template>
  <div id="globalSider">
    <a-layout-sider v-if="loginUserStore.loginUser.id" width="200" breakpoint="lg" collapsed-width="0">
      <a-menu v-model:selectedKeys="current" mode="inline" :items="menuItems" @click="doMenuClick" />
    </a-layout-sider>
  </div>
</template>
<script lang="ts" setup>
import { computed, h, ref, watchEffect } from 'vue'
import { PictureOutlined, TeamOutlined, UserOutlined } from '@ant-design/icons-vue'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { SPACE_TYPE_ENUM } from '@/constant/space'
import { listMyTeamSpace } from '@/API/spaceUserController'
import { message } from 'ant-design-vue'

const loginUserStore = useLoginUserStore()

const fixedMenuItems = [
  {
    key: '/',
    icon: () => h(PictureOutlined),
    label: '公共图库',
  },
  {
    key: '/my_space',
    label: '我的空间',
    icon: () => h(UserOutlined),
  },
  {
    key: '/add_space?type=' + SPACE_TYPE_ENUM.TEAM,
    label: '创建团队',
    icon: () => h(TeamOutlined),
  },
]

const teamSpaceList = ref<API.SpaceUserVO[]>([])
const menuItems = computed(() => {
  if (teamSpaceList.value.length < 1) {
    return fixedMenuItems
  }
  const teamSpaceSubMenus = teamSpaceList.value.map((spaceUser) => {
    const space = spaceUser.space
    return {
      key: '/space/' + spaceUser.spaceId,
      label: space?.spaceName,
    }
  })
  const teamSpaceMenuGroup = {
    type: 'group',
    label: '我的团队',
    key: 'teamSpace',
    children: teamSpaceSubMenus,
  }
  return [...fixedMenuItems, teamSpaceMenuGroup]
})

const fetchTeamSpaceList = async () => {
  console.log('开始获取团队空间列表')
  try {
    const res = await listMyTeamSpace()
    console.log('API响应:', res)
    if (res.data.code === 0 && res.data.data) {
      console.log('团队空间数据:', res.data.data)
      teamSpaceList.value = res.data.data
    } else {
      console.error('API返回错误:', res.data)
      message.error('加载我的团队空间失败，' + res.data.message)
    }
  } catch (error) {
    console.error('API调用失败:', error)
    message.error('加载我的团队空间失败，请检查网络连接')
  }
}

watchEffect(() => {
  console.log('监听登录状态变化:', loginUserStore.loginUser)
  if (loginUserStore.loginUser.id) {
    console.log('用户已登录，获取团队空间列表')
    fetchTeamSpaceList()
  } else {
    console.log('用户未登录，清空团队空间列表')
    teamSpaceList.value = []
  }
})

const router = useRouter()
const current = ref<string[]>([])
router.afterEach((to, from, next) => {
  current.value = [to.path]
})

const doMenuClick = ({ key }) => {
  router.push(key)
}
</script>

<style scoped>
#globalSider .ant-layout-sider {
  background: none;
}
</style>
