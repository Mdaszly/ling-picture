import { getLoginUser, userLogout } from "@/API/userController";
import { defineStore } from "pinia";
import { ref } from "vue";

export const useLoginUserStore = defineStore("loginUser", () => {
  const loginUser = ref<API.UserLoginVO>({
    userName: "未登录",
  });
  // 获取当前登录用户
  async function fetchLoginUser() {
    try {
      const res = await getLoginUser();
      if (res.data.code === 0 && res.data.data) {
        loginUser.value = res.data.data;
      }
    } catch (error) {
      console.error('获取登录用户失败:', error);
      // 错误时保持默认状态，不影响应用渲染
    }
      // // 测试用户登录，3 秒后登录
      // setTimeout(() => {
      //   loginUser.value = { userName: '测试用户', id: 1 }
      // }, 3000)
    
  }
  
  // 用户登出
  async function logout() {
    const res = await userLogout();
    if (res.data.code === 0) {
      loginUser.value = {
        userName: "未登录",
      };
    }
    return res;
  }

  /**
 * 设置登录用户信息
 * @param newLoginUser 新的用户信息对象
 * @description 直接更新登录用户的状态，用于登出后重置用户信息或手动设置用户信息
 */
  function setLoginUser(newLoginUser: any) {
    loginUser.value = newLoginUser;
  }

  return { loginUser, setLoginUser, fetchLoginUser, logout };
});