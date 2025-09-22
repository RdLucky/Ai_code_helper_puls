import axios from 'axios'
import { getToken, removeToken } from './auth.js'
import router from '@/router'

// 创建axios实例
const request = axios.create({
  baseURL: 'http://localhost:8081/api',
  timeout: 30000
})

// 请求拦截器 - 自动添加token
request.interceptors.request.use(
  config => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    console.error('请求拦截器错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器 - 处理401错误
request.interceptors.response.use(
  response => {
    return response
  },
  error => {
    console.error('响应拦截器错误:', error)
    
    // 如果是401错误，说明token无效或过期
    if (error.response && error.response.status === 401) {
      console.log('收到401错误')
      
      // 只有在非登录和非注册页面时才自动跳转和清理token
      const currentPath = router.currentRoute.value.path
      if (currentPath !== '/login' && currentPath !== '/register') {
        console.log('Token无效或过期，清理token并跳转登录页')
        removeToken()
        router.push({
          path: '/login',
          query: { redirect: router.currentRoute.value.fullPath }
        })
      }
    }
    
    return Promise.reject(error)
  }
)

export default request
