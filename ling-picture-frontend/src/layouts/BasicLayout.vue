<template>
  <div id="basiclayout">
    <a-layout style="min-height: 100vh">
      <a-layout-header :class="['header', { 'scrolled': isScrolled }]">
        <GlobalHeader />
      </a-layout-header>
      <a-layout>
        <a-layout-sider v-model:collapsed="collapsed" :width="220" :collapsed-width="80" class="sider">
          <div class="sider-trigger" @click="toggleSider">
            <MenuFoldOutlined v-if="!collapsed" />
            <MenuUnfoldOutlined v-else />
          </div>
          <a-menu mode="inline" :selected-keys="[currentRoute]" :items="menuItems" class="menu" @click="handleMenuClick" />
        </a-layout-sider>
        <a-layout-content :class="['content', { collapsed }]">
          <router-view v-slot="{ Component, route: current }">
            <Transition name="fade" mode="out-in">
              <component :is="Component" :key="current.fullPath" />
            </Transition>
          </router-view>
        </a-layout-content>
      </a-layout>
      <a-layout-footer class="footer" v-if="!footerCollapsed">
        <div class="footer-content">
          <a-button type="text" size="small" @click="toggleFooter" class="toggle-button">
            <CaretUpOutlined />
          </a-button>
        </div>
      </a-layout-footer>
      <a-layout-footer class="footer collapsed" v-else>
        <div class="footer-content">
          <a-button type="text" size="small" @click="toggleFooter" class="toggle-button">
            <CaretDownOutlined />
          </a-button>
        </div>
      </a-layout-footer>
    </a-layout>
  </div>
</template>

<script setup lang="ts">
import GlobalHeader from '../components/GlobalHeader.vue'
import { ref, computed, watchEffect, onMounted, onUnmounted, h } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { CaretUpOutlined, CaretDownOutlined, HomeOutlined, PictureOutlined, UserOutlined, DatabaseOutlined, MenuFoldOutlined, MenuUnfoldOutlined, PlusOutlined, TeamOutlined } from '@ant-design/icons-vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { useTeamSpaceStore } from '@/stores/useTeamSpaceStore'
import { SPACE_TYPE_ENUM } from '@/constant/space'

const router = useRouter()
const route = useRoute()
const loginUserStore = useLoginUserStore()
const teamSpaceStore = useTeamSpaceStore()

const collapsed = ref(false)
const footerCollapsed = ref(false)
const isScrolled = ref(false)
const teamSpaceList = computed(() => teamSpaceStore.teamSpaceList)

const currentRoute = computed(() => route.path)

const menuItems = computed(() => {
  const fixedMenuItems = [
    {
      key: '/',
      icon: () => h(HomeOutlined),
      label: collapsed.value ? '' : '公共图库'
    },
    {
      key: '/my_space',
      icon: () => h(DatabaseOutlined),
      label: collapsed.value ? '' : '我的空间'
    },
    {
      key: '/add_picture',
      icon: () => h(PlusOutlined),
      label: collapsed.value ? '' : '创建图片'
    },
    {
      key: '/add_space?type=' + SPACE_TYPE_ENUM.TEAM,
      icon: () => h(TeamOutlined),
      label: collapsed.value ? '' : '创建团队'
    }
  ]
  
  if (teamSpaceList.value.length < 1) {
    return fixedMenuItems
  }
  
  const teamSpaceSubMenus = teamSpaceList.value.map((spaceUser) => {
    const space = spaceUser.space
    return {
      key: '/space/' + spaceUser.spaceId,
      label: space?.spaceName
    }
  })
  
  const teamSpaceMenuGroup = {
    type: 'group',
    label: collapsed.value ? '' : '我的团队',
    key: 'teamSpace',
    children: teamSpaceSubMenus
  }
  
  return [...fixedMenuItems, teamSpaceMenuGroup]
})

const toggleSider = () => {
  collapsed.value = !collapsed.value
}

const toggleFooter = () => {
  footerCollapsed.value = !footerCollapsed.value
}

const handleMenuClick = ({ key }: { key: string }) => {
  router.push(key)
}

watchEffect(() => {
  if (loginUserStore.loginUser.id) {
    teamSpaceStore.fetchTeamSpaceList()
  } else {
    teamSpaceStore.clearTeamSpaceList()
  }
})

router.afterEach(() => {
  if (loginUserStore.loginUser.id) {
    teamSpaceStore.fetchTeamSpaceList()
  }
})

const handleScroll = () => {
  isScrolled.value = window.scrollY > 50
}

onMounted(() => {
  window.addEventListener('scroll', handleScroll)
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
})
</script>

<style scoped>
#basiclayout {
  width: 100%;
  height: 100%;
}

#basiclayout .header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 1000;
  background: rgba(255, 255, 255, 0.95);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
  height: 64px;
}

#basiclayout .header.scrolled {
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  height: 56px;
}

#basiclayout .header.scrolled .ant-layout-header {
  padding: 0 24px;
  height: 56px;
  line-height: 56px;
}

#basiclayout .sider {
  background: white;
  position: fixed;
  left: 0;
  top: 64px;
  bottom: 0;
  z-index: 998;
  transition: all 0.3s ease;
  border-right: 1px solid #f0f0f0;
}

#basiclayout .sider-trigger {
  height: 40px;
  margin: 12px 12px 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  color: #4b5563;
  background: #f7f8fa;
  cursor: pointer;
  transition: transform 0.3s ease, color 0.3s ease, background-color 0.3s ease;
}

#basiclayout .sider-trigger:hover {
  color: #1677ff;
  background: #e6f4ff;
  transform: translateY(-1px);
}

#basiclayout .menu {
  margin-top: 8px;
}

#basiclayout .menu .ant-menu-item {
  margin: 8px 16px;
  border-radius: 8px;
  transition: transform 0.3s ease, box-shadow 0.3s ease, background-color 0.3s ease;
}

#basiclayout .menu .ant-menu-item:hover {
  transform: translateX(3px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

#basiclayout :deep(.ant-menu-inline .ant-menu-item) {
  color: #333;
}

#basiclayout :deep(.ant-menu-inline .ant-menu-item-selected) {
  color: #1890ff;
  background-color: #e6f7ff;
}

#basiclayout .content {
  margin-bottom: 60px;
  padding: 20px;
  margin-top: 80px;
  margin-left: 220px;
  width: calc(100% - 220px);
  box-sizing: border-box;
  transition: margin-left 0.3s ease, width 0.3s ease, margin-top 0.3s ease;
  min-height: calc(100vh - 140px);
}

#basiclayout .header.scrolled + .ant-layout .content {
  margin-top: 72px;
  min-height: calc(100vh - 132px);
}

#basiclayout .content.collapsed {
  margin-left: 80px;
  width: calc(100% - 80px);
}

#basiclayout .footer {
  background: #efefef;
  padding: 16px;
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  text-align: center;
  transition: all 0.3s ease;
  z-index: 999;
}

#basiclayout .footer.collapsed {
  padding: 4px;
  height: 32px;
}

#basiclayout .footer-content {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
}

#basiclayout .toggle-button {
  margin: 0;
  padding: 0;
  height: auto;
  line-height: 1;
}

#basiclayout .toggle-button:hover {
  color: #1890ff;
}

@media (max-width: 768px) {
  #basiclayout .sider {
    display: none;
  }
  
  #basiclayout .content {
    margin-left: 0;
    width: 100%;
  }
}
</style>