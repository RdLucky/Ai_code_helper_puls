import { createRouter, createWebHistory } from 'vue-router'
import { isAuthenticated } from '@/utils/auth.js'
import Login from '@/views/Login.vue'
import Register from '@/views/Register.vue'
import Chat from '@/views/Chat.vue'

const routes = [
  {
    path: '/',
    redirect: '/chat'
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: {
      requiresAuth: false
    }
  },
  {
    path: '/register',
    name: 'Register',
    component: Register,
    meta: {
      requiresAuth: false
    }
  },
  {
    path: '/chat',
    name: 'Chat',
    component: Chat,
    meta: {
      requiresAuth: true
    }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const authenticated = isAuthenticated()
  
  // 如果访问需要认证的路由但未登录，重定向到登录页
  if (to.meta.requiresAuth && !authenticated) {
    next({
      path: '/login',
      query: { redirect: to.fullPath }
    })
    return
  }
  
  // 如果已登录访问登录页或注册页，重定向到聊天页
  if ((to.path === '/login' || to.path === '/register') && authenticated) {
    next('/chat')
    return
  }
  
  next()
})

export default router
