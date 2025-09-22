// Token管理工具类
const TOKEN_KEY = 'ai_helper_token'
const TOKEN_TIMESTAMP_KEY = 'ai_helper_token_timestamp'

/**
 * 设置Token到localStorage
 * @param {string} token JWT token
 */
export function setToken(token) {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(TOKEN_TIMESTAMP_KEY, Date.now().toString())
}

/**
 * 从localStorage获取Token
 * @returns {string|null} JWT token或null
 */
export function getToken() {
    const token = localStorage.getItem(TOKEN_KEY)
    const timestamp = localStorage.getItem(TOKEN_TIMESTAMP_KEY)
    
    if (!token || !timestamp) {
        return null
    }
    
    // 检查token是否过期（1小时 = 3600000毫秒）
    const now = Date.now()
    const tokenAge = now - parseInt(timestamp)
    const ONE_HOUR = 60 * 60 * 1000
    
    if (tokenAge > ONE_HOUR) {
        // Token过期，清理
        removeToken()
        return null
    }
    
    return token
}

/**
 * 从localStorage移除Token
 */
export function removeToken() {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(TOKEN_TIMESTAMP_KEY)
}

/**
 * 检查用户是否已认证
 * @returns {boolean} 是否已认证
 */
export function isAuthenticated() {
    return getToken() !== null
}

/**
 * 解析JWT token获取用户信息（简单解析，不验证签名）
 * @param {string} token JWT token
 * @returns {object|null} 用户信息或null
 */
export function parseToken(token) {
    try {
        const parts = token.split('.')
        if (parts.length !== 3) {
            return null
        }
        
        const payload = parts[1]
        const decoded = atob(payload)
        return JSON.parse(decoded)
    } catch (error) {
        console.error('解析token失败:', error)
        return null
    }
}

/**
 * 获取当前用户信息
 * @returns {object|null} 用户信息或null
 */
export function getCurrentUser() {
    const token = getToken()
    if (!token) {
        return null
    }
    
    return parseToken(token)
}

