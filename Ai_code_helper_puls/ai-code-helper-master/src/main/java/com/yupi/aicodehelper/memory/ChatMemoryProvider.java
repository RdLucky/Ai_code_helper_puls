package com.yupi.aicodehelper.memory;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 智能聊天记忆提供者
 * 提供渐进式回退机制：Redis → 内存 → 默认
 */
@Component
public class ChatMemoryProvider {

    private static final Logger logger = LoggerFactory.getLogger(ChatMemoryProvider.class);

    private final StringRedisTemplate redisTemplate;

    public ChatMemoryProvider(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 为指定用户创建聊天记忆
     * 
     * @param userId 用户ID
     * @param maxMessages 最大消息数
     * @return ChatMemory实例
     */
    public ChatMemory createChatMemory(String userId, int maxMessages) {
        if (userId == null) {
            logger.warn("userId为空，使用默认内存存储");
            return MessageWindowChatMemory.withMaxMessages(maxMessages);
        }

        // 检查Redis是否可用
        if (isRedisAvailable()) {
            logger.debug("Redis可用，为用户创建Redis聊天记忆: userId={}", userId);
            return new ImprovedRedisChatMemory(redisTemplate, userId, maxMessages);
        } else {
            logger.warn("Redis不可用，为用户使用内存存储: userId={}", userId);
            return MessageWindowChatMemory.withMaxMessages(maxMessages);
        }
    }

    /**
     * 检查Redis是否可用
     */
    private boolean isRedisAvailable() {
        try {
            // 简单的连接测试
            redisTemplate.opsForValue().get("test:connection:check");
            return true;
        } catch (Exception e) {
            logger.debug("Redis连接检查失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 获取Redis模板（用于测试）
     */
    public StringRedisTemplate getRedisTemplate() {
        return redisTemplate;
    }
}

