package com.yupi.aicodehelper.ai;

import com.yupi.aicodehelper.memory.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

@Configuration
public class AiCodeHelperServiceFactory {

    private static final Logger logger = LoggerFactory.getLogger(AiCodeHelperServiceFactory.class);

    @Resource
    private ChatModel myQwenChatModel;

    @Autowired(required = false)
    private StreamingChatModel qwenStreamingChatModel;

    @Autowired(required = false)
    private ChatModel deepseekChatModel;

    @Autowired(required = false)
    private StreamingChatModel deepseekStreamingChatModel;

    @Autowired(required = false)
    private ChatModel zhipuChatModel;

    @Autowired(required = false)
    private StreamingChatModel zhipuStreamingChatModel;

    @Autowired(required = false)
    private ContentRetriever contentRetriever;

    @Autowired
    private ChatMemoryProvider chatMemoryProvider;

    @Bean
    public AiCodeHelperService aiCodeHelperServiceQwen() {
        // 构造 AI Service，智能选择存储方式
        AiCodeHelperService aiCodeHelperService = AiServices.builder(AiCodeHelperService.class)
                .chatModel(myQwenChatModel)
                .streamingChatModel(qwenStreamingChatModel)
                .chatMemoryProvider(memoryId -> {
                    // 尝试从SecurityContext获取用户ID
                    String userId = getCurrentUserId();
                    logger.debug("创建聊天记忆: memoryId={}, userId={}", memoryId, userId);
                    return chatMemoryProvider.createChatMemory(userId, 10);
                })
                .build();
        return aiCodeHelperService;
    }

    /**
     * 从SecurityContext获取当前用户ID
     */
    private String getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof User) {
                User user = (User) authentication.getPrincipal();
                return user.getUsername();
            }
        } catch (Exception e) {
            logger.debug("获取用户ID失败: {}", e.getMessage());
        }
        return null;
    }

    @Bean
    public AiCodeHelperService aiCodeHelperServiceDeepseek() {
        if (deepseekChatModel == null) {
            return null;
        }
        return AiServices.builder(AiCodeHelperService.class)
                .chatModel(deepseekChatModel)
                .streamingChatModel(deepseekStreamingChatModel)
                .chatMemoryProvider(memoryId -> {
                    // 尝试从SecurityContext获取用户ID
                    String userId = getCurrentUserId();
                    logger.debug("创建聊天记忆: memoryId={}, userId={}", memoryId, userId);
                    return chatMemoryProvider.createChatMemory(userId, 10);
                })
                .build();
    }

    @Bean
    public AiCodeHelperService aiCodeHelperServiceZhipu() {
        if (zhipuChatModel == null) {
            return null;
        }
        return AiServices.builder(AiCodeHelperService.class)
                .chatModel(zhipuChatModel)
                .streamingChatModel(zhipuStreamingChatModel)
                .chatMemoryProvider(memoryId -> {
                    // 尝试从SecurityContext获取用户ID
                    String userId = getCurrentUserId();
                    logger.debug("创建聊天记忆: memoryId={}, userId={}", memoryId, userId);
                    return chatMemoryProvider.createChatMemory(userId, 10);
                })
                .build();
    }
}
