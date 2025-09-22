package com.yupi.aicodehelper.memory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 改进版Redis聊天记忆实现
 * 特点：
 * 1. 确保消息列表永远非空
 * 2. 简化的消息序列化格式
 * 3. 优雅的错误处理和回退机制
 */
public class ImprovedRedisChatMemory implements ChatMemory {

    private static final Logger logger = LoggerFactory.getLogger(ImprovedRedisChatMemory.class);
    
    private static final String CHAT_KEY_PREFIX = "chat:v2:";
    private static final Duration DEFAULT_TTL = Duration.ofHours(1);
    private static final String DEFAULT_SYSTEM_MESSAGE = "你是编程领域的小助手，帮助用户解答编程学习和求职面试相关的问题。";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final String userId;
    private final int maxMessages;
    
    // 内存回退存储
    private final List<ChatMessage> fallbackMessages;

    public ImprovedRedisChatMemory(StringRedisTemplate redisTemplate, String userId, int maxMessages) {
        this.redisTemplate = redisTemplate;
        this.userId = userId;
        this.maxMessages = maxMessages;
        this.objectMapper = new ObjectMapper();
        this.fallbackMessages = new ArrayList<>();
        
        // 确保至少有系统消息
        this.fallbackMessages.add(SystemMessage.from(DEFAULT_SYSTEM_MESSAGE));
        
        logger.debug("创建ImprovedRedisChatMemory: userId={}, maxMessages={}", userId, maxMessages);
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

        logger.debug("添加消息: userId={}, messageType={}", userId, message.type());
        
        // 同时更新Redis和内存回退
        try {
            addToRedis(message);
        } catch (Exception e) {
            logger.warn("Redis存储失败，使用内存回退: userId={}, error={}", userId, e.getMessage());
        }
        
        // 总是更新内存回退
        addToFallback(message);
    }

    @Override
    public List<ChatMessage> messages() {
        try {
            List<ChatMessage> redisMessages = getFromRedis();
            if (!redisMessages.isEmpty()) {
                logger.debug("从Redis获取消息: userId={}, count={}", userId, redisMessages.size());
                return redisMessages;
            }
        } catch (Exception e) {
            logger.warn("Redis读取失败，使用内存回退: userId={}, error={}", userId, e.getMessage());
        }
        
        // 回退到内存存储
        logger.debug("使用内存回退: userId={}, count={}", userId, fallbackMessages.size());
        return new ArrayList<>(fallbackMessages);
    }

    @Override
    public void clear() {
        try {
            String key = CHAT_KEY_PREFIX + userId;
            redisTemplate.delete(key);
            logger.debug("清除Redis聊天历史: userId={}", userId);
        } catch (Exception e) {
            logger.warn("清除Redis失败: userId={}, error={}", userId, e.getMessage());
        }
        
        // 清除内存回退，但保留系统消息
        fallbackMessages.clear();
        fallbackMessages.add(SystemMessage.from(DEFAULT_SYSTEM_MESSAGE));
        logger.debug("清除内存聊天历史: userId={}", userId);
    }

    /**
     * 添加消息到Redis
     */
    private void addToRedis(ChatMessage message) {
        List<SimpleMessage> simpleMessages = getSimpleMessagesFromRedis();
        simpleMessages.add(SimpleMessage.from(message));
        
        // 保持最大消息数限制（保留系统消息）
        if (simpleMessages.size() > maxMessages) {
            // 保留第一条系统消息
            List<SimpleMessage> trimmed = new ArrayList<>();
            if (!simpleMessages.isEmpty() && "system".equals(simpleMessages.get(0).role)) {
                trimmed.add(simpleMessages.get(0));
            }
            // 添加最新的消息
            int startIndex = Math.max(1, simpleMessages.size() - maxMessages + 1);
            trimmed.addAll(simpleMessages.subList(startIndex, simpleMessages.size()));
            simpleMessages = trimmed;
        }
        
        saveSimpleMessagesToRedis(simpleMessages);
    }

    /**
     * 从Redis获取消息
     */
    private List<ChatMessage> getFromRedis() {
        List<SimpleMessage> simpleMessages = getSimpleMessagesFromRedis();
        List<ChatMessage> chatMessages = new ArrayList<>();
        
        for (SimpleMessage simple : simpleMessages) {
            ChatMessage chatMessage = simple.toChatMessage();
            if (chatMessage != null) {
                chatMessages.add(chatMessage);
            }
        }
        
        // 确保至少有系统消息
        if (chatMessages.isEmpty()) {
            chatMessages.add(SystemMessage.from(DEFAULT_SYSTEM_MESSAGE));
        }
        
        return chatMessages;
    }

    /**
     * 添加到内存回退
     */
    private void addToFallback(ChatMessage message) {
        fallbackMessages.add(message);
        
        // 保持最大消息数限制
        if (fallbackMessages.size() > maxMessages) {
            // 保留第一条系统消息
            List<ChatMessage> trimmed = new ArrayList<>();
            if (!fallbackMessages.isEmpty() && fallbackMessages.get(0) instanceof SystemMessage) {
                trimmed.add(fallbackMessages.get(0));
            }
            // 添加最新的消息
            int startIndex = Math.max(1, fallbackMessages.size() - maxMessages + 1);
            trimmed.addAll(fallbackMessages.subList(startIndex, fallbackMessages.size()));
            fallbackMessages.clear();
            fallbackMessages.addAll(trimmed);
        }
    }

    /**
     * 从Redis获取简化消息列表
     */
    private List<SimpleMessage> getSimpleMessagesFromRedis() {
        try {
            String key = CHAT_KEY_PREFIX + userId;
            String json = redisTemplate.opsForValue().get(key);
            if (json == null) {
                // 返回包含系统消息的默认列表
                List<SimpleMessage> defaultMessages = new ArrayList<>();
                defaultMessages.add(new SimpleMessage("system", DEFAULT_SYSTEM_MESSAGE));
                return defaultMessages;
            }
            return objectMapper.readValue(json, new TypeReference<List<SimpleMessage>>() {});
        } catch (Exception e) {
            logger.warn("从Redis读取简化消息失败: userId={}, error={}", userId, e.getMessage());
            List<SimpleMessage> defaultMessages = new ArrayList<>();
            defaultMessages.add(new SimpleMessage("system", DEFAULT_SYSTEM_MESSAGE));
            return defaultMessages;
        }
    }

    /**
     * 保存简化消息列表到Redis
     */
    private void saveSimpleMessagesToRedis(List<SimpleMessage> messages) {
        try {
            String key = CHAT_KEY_PREFIX + userId;
            String json = objectMapper.writeValueAsString(messages);
            redisTemplate.opsForValue().set(key, json, DEFAULT_TTL);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("序列化消息失败", e);
        }
    }

    /**
     * 简化的消息格式，便于序列化
     */
    public static class SimpleMessage {
        public String role;  // "system", "user", "assistant"
        public String content;

        public SimpleMessage() {}

        public SimpleMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public static SimpleMessage from(ChatMessage message) {
            String role = switch (message.type()) {
                case SYSTEM -> "system";
                case USER -> "user";
                case AI -> "assistant";
                default -> "user";
            };
            
            // 获取消息内容，根据不同类型使用不同方法
            String content = getMessageContent(message);
            return new SimpleMessage(role, content);
        }
        
        private static String getMessageContent(ChatMessage message) {
            try {
                switch (message.type()) {
                    case SYSTEM:
                        SystemMessage systemMsg = (SystemMessage) message;
                        return systemMsg.text();
                    case USER:
                        UserMessage userMsg = (UserMessage) message;
                        // 对于UserMessage，尝试多种方法获取文本内容
                        return extractUserMessageText(userMsg);
                    case AI:
                        AiMessage aiMsg = (AiMessage) message;
                        return aiMsg.text();
                    default:
                        // 尝试通用的text()方法
                        try {
                            var method = message.getClass().getMethod("text");
                            return (String) method.invoke(message);
                        } catch (Exception e) {
                            return "无法获取消息内容";
                        }
                }
            } catch (Exception e) {
                return "无法获取消息内容";
            }
        }
        
        /**
         * 从UserMessage中提取纯文本内容
         */
        private static String extractUserMessageText(UserMessage userMsg) {
            try {
                // 方法1: 尝试singleText()
                try {
                    var singleTextMethod = userMsg.getClass().getMethod("singleText");
                    return (String) singleTextMethod.invoke(userMsg);
                } catch (Exception e1) {
                    // 方法2: 尝试text()
                    try {
                        var textMethod = userMsg.getClass().getMethod("text");
                        return (String) textMethod.invoke(userMsg);
                    } catch (Exception e2) {
                        // 方法3: 通过contents获取
                        try {
                            var contentsMethod = userMsg.getClass().getMethod("contents");
                            var contents = contentsMethod.invoke(userMsg);
                            if (contents instanceof java.util.List) {
                                java.util.List<?> contentList = (java.util.List<?>) contents;
                                if (!contentList.isEmpty()) {
                                    Object firstContent = contentList.get(0);
                                    // 尝试获取TextContent的text字段
                                    try {
                                        var textField = firstContent.getClass().getMethod("text");
                                        return (String) textField.invoke(firstContent);
                                    } catch (Exception e3) {
                                        // 如果是TextContent，尝试toString并提取
                                        String contentStr = firstContent.toString();
                                        if (contentStr.contains("text = \"")) {
                                            int start = contentStr.indexOf("text = \"") + 8;
                                            int end = contentStr.indexOf("\"", start);
                                            if (end > start) {
                                                return contentStr.substring(start, end);
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (Exception e3) {
                            // 继续尝试其他方法
                        }
                        
                        // 最后的尝试：解析toString()
                        String msgStr = userMsg.toString();
                        if (msgStr.contains("text = \"")) {
                            int start = msgStr.indexOf("text = \"") + 8;
                            int end = msgStr.indexOf("\"", start);
                            if (end > start) {
                                return msgStr.substring(start, end);
                            }
                        }
                        
                        return "无法提取用户消息内容";
                    }
                }
            } catch (Exception e) {
                return "无法提取用户消息内容";
            }
        }

        public ChatMessage toChatMessage() {
            if (content == null) return null;
            
            return switch (role) {
                case "system" -> SystemMessage.from(content);
                case "user" -> UserMessage.from(content);
                case "assistant" -> AiMessage.from(content);
                default -> UserMessage.from(content);
            };
        }
    }
}
