<template>
  <div class="globalHeader">
    <!-- 左侧标题栏 -->
    <RouterLink to="/">
      <div class="title-bar">
        <img class="logo" src="../assets/logo.png" alt="logo" />
        <div class="title">乐正绫云图库</div>
      </div>
    </RouterLink>

    <!-- 中间菜单 -->
    <a-menu v-model:selectedKeys="current" mode="horizontal" :theme="'light'" :items="items" class="menu"
      @click="doMenuClick" />

    <!-- 右侧登录状态 -->
    <div class="user-login-status">
      <div v-if="loginUserStore.loginUser?.id">
        <a-dropdown overlayClassName="user-dropdown-menu">
          <a-space class="user-trigger">
            <a-avatar :src="loginUserStore.loginUser.userAvatar" />
            {{ loginUserStore.loginUser.userName ?? '无名' }}
          </a-space>
          <template #overlay>
            <a-menu>
              <a-menu-item @click="goToProfile">
                <user-outlined />
                个人中心
              </a-menu-item>
              <a-menu-item @click="doLogout">
                <logout-outlined />
                退出登录
              </a-menu-item>
            </a-menu>
          </template>
        </a-dropdown>
      </div>
      <div v-else>
        <a-button type="primary" href="/user/login">登录</a-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { h, ref, computed } from 'vue'
import { HomeOutlined, LogoutOutlined, UserOutlined } from '@ant-design/icons-vue'
import { RouterLink } from 'vue-router'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/useLoginUserStore.ts'
import { userLogout } from "@/API/userController";
import { message } from 'ant-design-vue'
import type { MenuProps } from 'ant-design-vue'

const loginUserStore = useLoginUserStore()
const router = useRouter()
const current = ref<string[]>(['/'])

// 监听路由变化  更改当前选中项
router.afterEach((to, from, next) => {
  current.value = [to.path]
})

const doMenuClick = ({ key }: { key: string }) => {
  router.push({
    path: key,
  })
}


// 用户注销
const doLogout = async () => {
  const res = await userLogout()
  console.log(res)
  if (res.data.code === 0) {
    loginUserStore.setLoginUser({
      userName: '未登录',
    })
    message.success('退出登录成功')
    await router.push('/user/login')
  } else {
    message.error('退出登录失败，' + res.data.message)
  }
}

const goToProfile = () => {
  router.push('/user/profile')
}

// 菜单列表
const originItems = [
  {
    key: '/',
    icon: () => h(HomeOutlined),
    label: '主页',
    title: '主页',
  },
  {
    key: '/admin/userManage',
    label: '用户管理',
    title: '用户管理',
  },
  {
    key: '/add_picture',
    label: '创建图片',
    title: '创建图片',
  },
  {
    key: '/admin/pictureManage',
    label: '图片管理',
    title: '图片管理',
  },
  {
    key: '/admin/spaceManage',
    label: '空间管理',
    title: '空间管理',
  },
]

// 过滤菜单项
const filterMenus = (menus = [] as MenuProps['items']) => {
  return menus?.filter((menu) => {
    if (menu && typeof menu.key === 'string' && menu.key.startsWith('/admin')) {
      const loginUser = loginUserStore.loginUser
      if (!loginUser || loginUser.userRole !== "admin") {
        return false
      }
    }
    return true
  })
}

// 展示在菜单的路由数组
const items = computed<MenuProps['items']>(() => filterMenus(originItems))
</script>

<style scoped>
.globalHeader {
  background: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 40px;
  height: 64px;
  transition: box-shadow var(--motion-duration-normal) var(--motion-ease-standard);
}

.title-bar {
  display: flex;
  align-items: center;
}

.logo {
  height: 40px;
  margin-right: 8px;
}

.title {
  font-size: 18px;
  margin-left: 16px;
  font-style: italic;
  transition: transform var(--motion-duration-fast) var(--motion-ease-smooth);
}

.title-bar:hover .title {
  transform: translateX(2px);
}

.menu {
  flex: 1;
  margin: 0 24px;
}

:deep(.menu .ant-menu-item) {
  transition: color var(--motion-duration-fast) var(--motion-ease-smooth),
    background-color var(--motion-duration-fast) var(--motion-ease-smooth),
    transform var(--motion-duration-fast) var(--motion-ease-smooth);
}

:deep(.menu .ant-menu-item:hover) {
  transform: translateY(-1px);
}

.user-login-status {
  margin-right: 16px;
}

.user-trigger {
  padding: 4px 10px;
  border-radius: 999px;
  transition: background-color var(--motion-duration-fast) var(--motion-ease-smooth),
    transform var(--motion-duration-fast) var(--motion-ease-smooth);
}

.user-trigger:hover {
  background: #f1f5f9;
  transform: translateY(-1px);
}

:deep(.user-dropdown-menu .ant-dropdown-menu) {
  animation: dropdownIn var(--motion-duration-normal) var(--motion-ease-standard);
  transform-origin: top right;
}

@keyframes dropdownIn {
  from {
    opacity: 0;
    transform: translateY(-6px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}
</style>