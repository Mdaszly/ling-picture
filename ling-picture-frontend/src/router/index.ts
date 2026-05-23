import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import UserLoginPage from '../pages/user/UserLoginPage.vue'
import UserRegisterPage from '../pages/user/UserRegisterPage.vue'
import UserManagementPage from '../pages/user/UserManagementPage.vue'
import AddPicturePage from '../pages/user/AddPicturePage.vue'
import AddPictureBatchPage from '../pages/user/AddPictureBatchPage.vue'
import PictureManagePage from '../pages/admin/PictureManagePage.vue'
import PictureDetailPage from '../pages/user/PictureDetailPage.vue'
import TagCategoryManagePage from '../pages/admin/TagCategoryManagePage.vue'
import SpaceManagePage from '../pages/admin/SpaceManagePage.vue'
import AddSpacePage from '../pages/user/AddSpacePage.vue'
import MySpacePage from '../pages/user/MySpacePage.vue'
import UserProfilePage from '../pages/user/UserProfilePage.vue'
import SpaceDetailPage from '../pages/SpaceDetailPage.vue'
import SpaceAnalyzePage from '../pages/SpaceAnalyzePage.vue'
import SpaceUserManagePage from '../pages/admin/SpaceUserManagePage.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/user/login',
      name: '用户登录',
      component: UserLoginPage,
    },
    {
      path: '/user/register',
      name: '用户注册',
      component: UserRegisterPage,
    },

    {
      path: '/admin/userManage',
      name: '用户管理',
      component: UserManagementPage,
    },

    {
      path: '/add_picture',
      name: '创建图片',
      component: AddPicturePage,
    },
    {
      path: '/add_picture/batch',
      name: '批量创建图片',
      component: AddPictureBatchPage,
    },
    {
      path: '/admin/pictureManage',
      name: '图片管理',
      component: PictureManagePage,
    },
    {
      path: '/picture/:id',
      name: '图片详情',
      component: PictureDetailPage,
      props: true,
    },
    {
      path: '/admin/tagCategoryManage',
      name: '标签分类管理',
      component: TagCategoryManagePage,
    },
    {
      path: '/admin/spaceManage',
      name: '空间管理',
      component: SpaceManagePage,
    },
    {
      path: '/add_space',
      name: 'AddSpace',
      component: AddSpacePage,
      meta: {
        title: '创建空间',
        requiresAuth: true,
      },
    },
    {
      path: '/my_space',
      name: 'MySpace',
      component: MySpacePage,
      meta: {
        title: '我的空间',
        requiresAuth: true,
      },
    },
    {
      path: '/user/profile',
      name: '个人资料',
      component: UserProfilePage,
      meta: {
        title: '个人资料',
        requiresAuth: true,
      },
    },
    {
      path: '/space/:id',
      name: '空间详情',
      component: SpaceDetailPage,
      props: true,
    },
    {
      path: '/space_analyze',
      name: '空间分析',
      component: SpaceAnalyzePage,
    },
    {
      path: '/spaceUserManage/:id',
      name: '空间成员管理',
      component: SpaceUserManagePage,
      props: true,
    },

    {
      path: '/about',
      name: 'about',
      component: () => import('../views/AboutView.vue'),
    },
  ],
})

export default router
