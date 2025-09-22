<template>
  <div class="register-container">
    <div class="register-card">
      <div class="register-header">
        <div class="logo">🤖</div>
        <h2 class="title">AI 编程小助手</h2>
        <p class="subtitle">创建新账户</p>
      </div>
      
      <form @submit.prevent="handleRegister" class="register-form">
        <div class="form-group">
          <label for="username">用户名</label>
          <input
            id="username"
            v-model="form.username"
            type="text"
            placeholder="3-20个字符，支持字母数字下划线"
            :disabled="loading"
            @blur="checkUsername"
            @input="clearUsernameValidation"
            required
          />
          <div v-if="usernameValidation.message" 
               :class="['validation-message', usernameValidation.type]">
            {{ usernameValidation.message }}
          </div>
        </div>
        
        <div class="form-group">
          <label for="password">密码</label>
          <input
            id="password"
            v-model="form.password"
            type="password"
            placeholder="6-20个字符"
            :disabled="loading"
            @input="checkPasswordStrength"
            required
          />
          <div v-if="passwordStrength.message" class="password-strength">
            <div class="strength-bar">
              <div 
                class="strength-fill" 
                :class="passwordStrength.level"
                :style="{ width: getStrengthWidth() }"
              ></div>
            </div>
            <span :class="['strength-text', passwordStrength.level]">
              {{ passwordStrength.message }}
            </span>
          </div>
        </div>
        
        <div class="form-group">
          <label for="confirmPassword">确认密码</label>
          <input
            id="confirmPassword"
            v-model="form.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            :disabled="loading"
            @input="checkPasswordMatch"
            @blur="checkPasswordMatch"
            required
          />
          <div v-if="passwordMatchMessage" 
               :class="['validation-message', passwordMatch ? 'success' : 'error']">
            {{ passwordMatchMessage }}
          </div>
        </div>
        
        <div v-if="errorMessage" class="error-message">
          {{ errorMessage }}
        </div>
        
        <button
          type="submit"
          class="register-button"
          :disabled="loading || !isFormValid"
        >
          <span v-if="loading" class="loading-spinner"></span>
          {{ loading ? '注册中...' : '注册' }}
        </button>
      </form>
      
      <div class="register-footer">
        <p class="login-link">
          已有账户？ 
          <router-link to="/login" class="link">立即登录</router-link>
        </p>
      </div>
    </div>
  </div>
</template>

<script>
import request from '@/utils/request.js'
import { setToken } from '@/utils/auth.js'

export default {
  name: 'Register',
  data() {
    return {
      form: {
        username: '',
        password: '',
        confirmPassword: ''
      },
      loading: false,
      errorMessage: '',
      usernameValidation: {
        message: '',
        type: '' // 'success', 'error', 'warning'
      },
      passwordStrength: {
        strength: 0,
        level: 'weak',
        message: ''
      },
      passwordMatch: false,
      passwordMatchMessage: '',
      checkingUsername: false
    }
  },
  computed: {
    isFormValid() {
      // 基本表单验证
      const basicValid = this.form.username.length >= 3 &&
                        this.form.password.length >= 6 &&
                        this.form.confirmPassword.length >= 6 &&
                        this.passwordMatch;
      
      // 用户名验证：如果有验证结果，必须是成功的；如果没有验证过，则允许通过
      const usernameValid = this.usernameValidation.type === '' || this.usernameValidation.type === 'success';
      
      return basicValid && usernameValid;
    }
  },
  methods: {
    async handleRegister() {
      this.loading = true
      this.errorMessage = ''
      
      // 在注册前先检查用户名（如果还没有检查过）
      if (this.usernameValidation.type === '') {
        await this.checkUsername()
        if (this.usernameValidation.type !== 'success') {
          this.loading = false
          return
        }
      }
      
      try {
        const response = await request.post('/auth/register', {
          username: this.form.username,
          password: this.form.password
        })
        
        console.log('注册响应:', response)
        
        // 注册成功，保存token并跳转
        if (response.data && response.data.token) {
          const { token } = response.data
          setToken(token)
          
          // 显示成功消息并跳转到聊天页面
          this.$router.push('/chat')
        } else {
          this.errorMessage = '注册响应格式错误'
        }
      } catch (error) {
        console.error('注册失败:', error)
        console.error('错误响应:', error.response)
        
        if (error.response) {
          const { status, data } = error.response
          console.log('错误状态:', status)
          console.log('错误数据:', data)
          
          if (data) {
            const { message, errors } = data
            if (errors) {
              // 显示表单验证错误
              this.errorMessage = Object.values(errors).join(', ')
            } else {
              this.errorMessage = message || `注册失败 (${status})`
            }
          } else {
            this.errorMessage = `注册失败，状态码: ${status}`
          }
        } else if (error.request) {
          this.errorMessage = '无法连接到服务器，请检查网络连接'
        } else {
          this.errorMessage = '注册失败：' + error.message
        }
      } finally {
        this.loading = false
      }
    },
    
    async checkUsername() {
      if (!this.form.username || this.form.username.length < 3) {
        this.usernameValidation = {
          message: '用户名至少需要3个字符',
          type: 'error'
        }
        return
      }
      
      // 验证用户名格式
      if (!/^[a-zA-Z0-9_]+$/.test(this.form.username)) {
        this.usernameValidation = {
          message: '用户名只能包含字母、数字和下划线',
          type: 'error'
        }
        return
      }
      
      this.checkingUsername = true
      try {
        const response = await request.get(`/auth/check-username?username=${this.form.username}`)
        const { available, message } = response.data
        
        this.usernameValidation = {
          message: message,
          type: available ? 'success' : 'error'
        }
      } catch (error) {
        this.usernameValidation = {
          message: '检查用户名失败',
          type: 'error'
        }
      } finally {
        this.checkingUsername = false
      }
    },
    
    clearUsernameValidation() {
      this.usernameValidation = { message: '', type: '' }
    },
    
    async checkPasswordStrength() {
      if (!this.form.password) {
        this.passwordStrength = { strength: 0, level: 'weak', message: '' }
        return
      }
      
      try {
        const response = await request.post('/auth/check-password-strength', {
          password: this.form.password
        })
        
        this.passwordStrength = response.data
      } catch (error) {
        console.error('检查密码强度失败:', error)
      }
      
      // 重新检查密码匹配
      if (this.form.confirmPassword) {
        this.checkPasswordMatch()
      }
    },
    
    checkPasswordMatch() {
      if (!this.form.confirmPassword) {
        this.passwordMatch = false
        this.passwordMatchMessage = ''
        return
      }
      
      this.passwordMatch = this.form.password === this.form.confirmPassword
      this.passwordMatchMessage = this.passwordMatch ? '密码匹配' : '密码不匹配'
    },
    
    getStrengthWidth() {
      const strength = this.passwordStrength.strength
      if (strength <= 1) return '25%'
      if (strength === 2) return '50%'
      if (strength === 3) return '75%'
      return '100%'
    }
  }
}
</script>

<style scoped>
.register-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}

.register-card {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.1);
  padding: 40px;
  width: 100%;
  max-width: 450px;
}

.register-header {
  text-align: center;
  margin-bottom: 30px;
}

.logo {
  font-size: 48px;
  margin-bottom: 16px;
}

.title {
  font-size: 24px;
  font-weight: bold;
  color: #333;
  margin: 0 0 8px 0;
}

.subtitle {
  font-size: 14px;
  color: #666;
  margin: 0;
}

.register-form {
  margin-bottom: 24px;
}

.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin-bottom: 6px;
}

.form-group input {
  width: 100%;
  padding: 12px 16px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 14px;
  transition: border-color 0.2s ease;
  box-sizing: border-box;
}

.form-group input:focus {
  outline: none;
  border-color: #667eea;
  box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.form-group input:disabled {
  background-color: #f5f5f5;
  cursor: not-allowed;
}

.validation-message {
  font-size: 12px;
  margin-top: 4px;
  padding: 4px 8px;
  border-radius: 4px;
}

.validation-message.success {
  color: #22c55e;
  background-color: #f0fdf4;
  border: 1px solid #bbf7d0;
}

.validation-message.error {
  color: #ef4444;
  background-color: #fef2f2;
  border: 1px solid #fecaca;
}

.validation-message.warning {
  color: #f59e0b;
  background-color: #fffbeb;
  border: 1px solid #fed7aa;
}

.password-strength {
  margin-top: 8px;
}

.strength-bar {
  width: 100%;
  height: 4px;
  background-color: #e5e7eb;
  border-radius: 2px;
  overflow: hidden;
  margin-bottom: 4px;
}

.strength-fill {
  height: 100%;
  transition: width 0.3s ease;
}

.strength-fill.weak {
  background-color: #ef4444;
}

.strength-fill.medium {
  background-color: #f59e0b;
}

.strength-fill.strong {
  background-color: #22c55e;
}

.strength-text {
  font-size: 12px;
  font-weight: 500;
}

.strength-text.weak {
  color: #ef4444;
}

.strength-text.medium {
  color: #f59e0b;
}

.strength-text.strong {
  color: #22c55e;
}

.error-message {
  background-color: #fee;
  color: #c33;
  padding: 12px;
  border-radius: 6px;
  font-size: 14px;
  margin-bottom: 20px;
  border: 1px solid #fcc;
}

.register-button {
  width: 100%;
  padding: 12px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 16px;
  font-weight: 500;
  cursor: pointer;
  transition: opacity 0.2s ease;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.register-button:hover:not(:disabled) {
  opacity: 0.9;
}

.register-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.loading-spinner {
  width: 16px;
  height: 16px;
  border: 2px solid transparent;
  border-top: 2px solid currentColor;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.register-footer {
  text-align: center;
  padding-top: 20px;
  border-top: 1px solid #eee;
}

.login-link {
  font-size: 14px;
  color: #666;
  margin: 0;
}

.link {
  color: #667eea;
  text-decoration: none;
  font-weight: 500;
}

.link:hover {
  text-decoration: underline;
}

@media (max-width: 480px) {
  .register-container {
    padding: 10px;
  }
  
  .register-card {
    padding: 30px 20px;
  }
  
  .logo {
    font-size: 36px;
  }
  
  .title {
    font-size: 20px;
  }
}
</style>
