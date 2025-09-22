package com.yupi.aicodehelper.memory;

import com.yupi.aicodehelper.service.ChatHistoryService;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.memory.ChatMemory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 基于Redis的聊天记忆实现
 */
public class RedisChatMemory implements ChatMemory {

    private static final Logger logger = LoggerFactory.getLogger(RedisChatMemory.class);

    private final ChatHistoryService chatHistoryService;
    private final String userId;
    private final int maxMessages;

    public RedisChatMemory(ChatHistoryService chatHistoryService, String userId, int maxMessages) {
        this.chatHistoryService = chatHistoryService;
        this.userId = userId;
        this.maxMessages = maxMessages;
        logger.debug("创建RedisChatMemory: userId={}, maxMessages={}", userId, maxMessages);
    }

    @Override
    public Object id() {
        return userId;
    }

    @Override
    public void add(ChatMessage message) {
        if (message == null) {
            logger.warn("尝试添加空消息: userId={}", userId);
            return;
        }

        try {
            List<ChatMessage> messages = chatHistoryService.getChatHistory(userId);
            messages.add(message);
            
            // 保持最大消息数限制
            if (messages.size() > maxMessages) {
                messages = messages.subList(messages.size() - maxMessages, messages.size());
                logger.debug("聊天历史超过最大限制，保留最新{}条消息: userId={}", maxMessages, userId);
            }
            
            chatHistoryService.saveChatHistory(userId, messages);
            logger.debug("添加聊天消息成功: userId={}, messageType={}", userId, message.type());
        } catch (Exception e) {
            logger.error("添加聊天消息失败: userId={}, error={}", userId, e.getMessage(), e);
        }
    }

    @Override
    public List<ChatMessage> messages() {
        try {
            List<ChatMessage> messages = chatHistoryService.getChatHistory(userId);
            logger.debug("获取聊天消息: userId={}, count={}", userId, messages.size());
            return messages;
        } catch (Exception e) {
            logger.error("获取聊天消息失败: userId={}, error={}", userId, e.getMessage(), e);
            return List.of();
        }
    }

    @Override
    public void clear() {
        try {
            chatHistoryService.clearChatHistory(userId);
            logger.debug("清除聊天历史: userId={}", userId);
        } catch (Exception e) {
            logger.error("清除聊天历史失败: userId={}, error={}", userId, e.getMessage(), e);
        }
    }
}

