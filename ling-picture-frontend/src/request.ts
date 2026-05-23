import axios from 'axios'
import { message } from 'ant-design-vue'

// 创建 Axios 实例
const myAxios = axios.create({
  baseURL: '/api',     // 所有请求的基础 URL，使用 /api 前缀，通过 vite 代理转发到后端
  timeout: 60000,                      // 请求超时时间（毫秒），60秒
  withCredentials: true                // 允许携带 cookie（用于跨域登录状态保持）
})

// 全局请求拦截器
myAxios.interceptors.request.use(
  function (config) {
    // 在发送请求之前可以做一些处理，比如：
    // - 添加 token 到 headers
    // - 显示加载动画
    // - 日志记录等
    console.log('即将发送请求:', config.url)
    return config
  },
  function (error) {
    // 处理请求错误（如网络断开、超时等）
    console.error('请求发送失败:', error)
    return Promise.reject(error)
  }
)
// 全局响应拦截器
myAxios.interceptors.response.use(
  function (response) {
    const { data } = response // 解构出后端返回的数据

    // 如果后端返回 code === 40100，表示未登录或权限不足
    if (data.code === 40100) {
      // 排除特殊情况：如果是获取用户信息的请求（/user/get/login），
      // 或者当前页面已经是登录页，则不跳转
      if (
        !response.request.responseURL.includes('/user/get/login') &&
        !window.location.pathname.includes('/user/login')
      ) {
        // 提示用户需要登录
        message.warning('请先登录')

        // 跳转到登录页，并带上当前页面地址作为 redirect 参数
        window.location.href = `/user/login?redirect=${window.location.href}`
      }
    }

    // 正常返回响应数据给调用方
    return response
  },
  function (error) {
    // 处理响应错误（如 404、500、网络异常等）
    console.error('响应错误:', error)
    return Promise.reject(error)
  }
)
export default myAxios