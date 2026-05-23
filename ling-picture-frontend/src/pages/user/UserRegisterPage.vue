<template>
  <div id="userRegisterPage">
    <div class="bg-orb orb-1"></div>
    <div class="bg-orb orb-2"></div>
    <div class="bg-grid"></div>
    <h2 class="title">乐正绫云图库 - 用户注册</h2>
    <div class="desc">企业级智能协同云图库</div>
    <a-form :model="formState" name="basic" label-align="left" autocomplete="off" @finish="handleSubmit"
      class="login-form">
      <a-form-item name="userAccount" :rules="[{ required: true, message: '请输入账号' }]">
        <a-input v-model:value="formState.userAccount" placeholder="请输入账号" />
      </a-form-item>
      <a-form-item name="userPassword" :rules="[
        { required: true, message: '请输入密码' },
        { min: 8, message: '密码不能小于 8 位' }
      ]">
        <a-input-password v-model:value="formState.userPassword" placeholder="请输入密码" />
      </a-form-item>
      <a-form-item name="checkPassword" :rules="[
        { required: true, message: '请输入确认密码' },
        { min: 8, message: '确认密码不能小于 8 位' }
      ]">
        <a-input-password v-model:value="formState.checkPassword" placeholder="请输入确认密码" />
      </a-form-item>
      <div class="tips">
        已有账号？
        <RouterLink to="/user/login">去登录</RouterLink>
      </div>
      <a-form-item>
        <a-button type="primary" html-type="submit" style="width: 100%">注册</a-button>
      </a-form-item>
    </a-form>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'
import { useRouter } from 'vue-router'
import { RouterLink } from 'vue-router'
import { userRegister } from "@/API/userController";
import { message } from 'ant-design-vue'

// 表单数据模型
const formState = reactive<API.UserRegisterRequest>({
  userAccount: '',
  userPassword: '',
  checkPassword: ''
})

// 路由器
const router = useRouter()

// 提交表单
const handleSubmit = async (values: any) => {
  // 判断两次输入的密码是否一致
  if (formState.userPassword !== formState.checkPassword) {
    message.error('二次输入的密码不一致')
    return
  }

  try {
    const res = await userRegister(values)
    if (res.data.code === 0) {
      message.success('注册成功')
      router.push({
        path: '/user/login',
        replace: true
      })
    } else {
      message.error('注册失败，' + res.data.message)
    }
  } catch (error) {
    console.error('注册请求失败:', error)
    message.error('注册失败，网络错误或服务器无响应')
  }
}
</script>

<style scoped lang="less">
// 核心修改：外层容器实现水平+垂直居中，脱离BasicLayout的margin影响
#userRegisterPage {
  // 固定定位占满视口，实现垂直居中
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  // flex布局实现子元素居中
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  // 背景色兜底
  background-color: #f5f5f5;
  background: linear-gradient(135deg, #f9f9fa 0%, #eae5f0 100%);

  // 内层表单容器（原外层样式迁移）
  .login-form {
    width: 100%;
    max-width: 400px;
    padding: 32px;
    box-sizing: border-box;
    background-color: white;
    border-radius: 14px;
    box-shadow: 0 14px 34px rgba(15, 23, 42, 0.16);
    // 增加内边距，提升表单与背景对比度
    padding: 24px;
    border: 1px solid rgba(255, 255, 255, 0.6);
    backdrop-filter: blur(10px);
    animation: authCardIn var(--motion-duration-page) var(--motion-ease-standard);
  }
}

.bg-grid {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(148, 163, 184, 0.16) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.16) 1px, transparent 1px);
  background-size: 32px 32px;
  pointer-events: none;
}

.bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(26px);
  opacity: 0.52;
  pointer-events: none;
  animation: floatOrb 9s ease-in-out infinite;
}

.orb-1 {
  width: 240px;
  height: 240px;
  background: rgba(59, 130, 246, 0.35);
  top: 12%;
  left: 12%;
}

.orb-2 {
  width: 220px;
  height: 220px;
  background: rgba(14, 165, 233, 0.3);
  right: 14%;
  bottom: 14%;
  animation-delay: 1.2s;
}

.title {
  text-align: center;
  margin-bottom: 8px; // 减少标题下方间距
  font-size: 24px;
  font-weight: bold;
  color: #333;
  // 让标题相对于表单独立，增加留白
  margin-bottom: 16px;
  position: relative;
  z-index: 1;
}

.desc {
  text-align: center;
  color: #666; // 加深描述文字，提升可读性
  margin-bottom: 24px;
  font-size: 14px;
  position: relative;
  z-index: 1;
}

.tips {
  text-align: right;
  margin-bottom: 20px; // 增加提示区域下方间距
  color: #999;
  font-size: 13px;
}

.tips a {
  color: #007bff;
  text-decoration: none;
  font-weight: 500;
}

.tips a:hover {
  text-decoration: underline;
}

@keyframes floatOrb {
  0%,
  100% {
    transform: translateY(0px);
  }
  50% {
    transform: translateY(-14px);
  }
}

@keyframes authCardIn {
  from {
    opacity: 0;
    transform: translateY(16px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

// 输入框样式优化（减少拥挤感）
:deep(.a-input) {
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  height: 44px; // 加高输入框，提升操作舒适度
  padding: 0 12px;
  font-size: 14px;
  color: #333;
  margin-bottom: 4px; // 输入框底部轻微留白
}

:deep(.a-input:focus) {
  border-color: #007bff;
  outline: none;
  box-shadow: 0 0 0 2px rgba(0, 123, 255, 0.2);
}

// 表单项间距优化
:deep(.ant-form-item) {
  margin-bottom: 16px; // 统一表单项间距
}

// 按钮样式优化
:deep(.a-button[type="primary"]) {
  height: 44px; // 加高按钮，与输入框呼应
  border-radius: 4px;
  background-color: #007bff;
  border: none;
  color: white;
  font-size: 16px; // 加大按钮文字
  font-weight: 500;
}
</style>