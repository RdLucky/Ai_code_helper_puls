package com.yupi.aicodehelper.util;

/**
 * 用户上下文持有者
 */
public class UserContextHolder {
    
    private static final ThreadLocal<String> userIdHolder = new ThreadLocal<>();
    
    public static void setUserId(String userId) {
        userIdHolder.set(userId);
    }
    
    public static String getUserId() {
        return userIdHolder.get();
    }
    
    public static void clear() {
        userIdHolder.remove();
    }
}