package com.yupi.aicodehelper.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.ChatMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 聊天历史服务
 */
@Service
public class ChatHistoryService {

    private static final Logger logger = LoggerFactory.getLogger(ChatHistoryService.class);
    private static final String CHAT_KEY_PREFIX = "chat:history:";
    private static final Duration DEFAULT_TTL = Duration.ofHours(1);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Autowired
    public ChatHistoryService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 保存聊天历史
     */
    public void saveChatHistory(String userId, List<ChatMessage> messages) {
        if (userId == null || messages == null) {
            logger.warn("保存聊天历史失败: userId或messages为空");
            return;
        }

        try {
            String key = CHAT_KEY_PREFIX + userId;
            String jsonHistory = objectMapper.writeValueAsString(messages);
            redisTemplate.opsForValue().set(key, jsonHistory, DEFAULT_TTL);
            logger.debug("保存聊天历史成功: userId={}, messageCount={}", userId, messages.size());
        } catch (JsonProcessingException e) {
            logger.error("保存聊天历史失败: userId={}, error={}", userId, e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Redis操作失败: userId={}, error={}", userId, e.getMessage(), e);
        }
    }

    /**
     * 获取聊天历史
     */
    public List<ChatMessage> getChatHistory(String userId) {
        if (userId == null) {
            logger.warn("获取聊天历史失败: userId为空");
            return new ArrayList<>();
        }

        try {
            String key = CHAT_KEY_PREFIX + userId;
            String jsonHistory = redisTemplate.opsForValue().get(key);
            if (jsonHistory == null) {
                logger.debug("未找到聊天历史: userId={}", userId);
                return new ArrayList<>();
            }
            
            List<ChatMessage> messages = objectMapper.readValue(jsonHistory, new TypeReference<List<ChatMessage>>() {});
            logger.debug("获取聊天历史成功: userId={}, messageCount={}", userId, messages.size());
            return messages;
        } catch (JsonProcessingException e) {
            logger.error("解析聊天历史失败: userId={}, error={}", userId, e.getMessage(), e);
            return new ArrayList<>();
        } catch (Exception e) {
            logger.error("Redis操作失败: userId={}, error={}", userId, e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 清除聊天历史
     */
    public void clearChatHistory(String userId) {
        if (userId == null) {
            logger.warn("清除聊天历史失败: userId为空");
            return;
        }

        try {
            String key = CHAT_KEY_PREFIX + userId;
            Boolean deleted = redisTemplate.delete(key);
            logger.debug("清除聊天历史: userId={}, deleted={}", userId, deleted);
        } catch (Exception e) {
            logger.error("清除聊天历史失败: userId={}, error={}", userId, e.getMessage(), e);
        }
    }

    /**
     * 检查Redis连接状态
     */
    public boolean isRedisAvailable() {
        try {
            redisTemplate.opsForValue().get("test:connection");
            return true;
        } catch (Exception e) {
            logger.warn("Redis连接不可用: {}", e.getMessage());
            return false;
        }
    }
}