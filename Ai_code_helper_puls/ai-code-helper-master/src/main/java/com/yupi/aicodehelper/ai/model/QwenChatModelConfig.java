package com.yupi.aicodehelper.ai.model;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "langchain4j.community.dashscope.chat-model")
@Data
public class QwenChatModelConfig {

    private String modelName;

    private String apiKey;

    @Resource
    private ChatModelListener chatModelListener;

    @Bean
    public ChatModel myQwenChatModel() {
        return QwenChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .listeners(List.of(chatModelListener))
                .build();
    }


    // DeepSeek OpenAI-compatible
    @Bean
    public ChatModel deepseekChatModel(
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.deepseek.api-key:}") String deepseekApiKey,
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.deepseek.base-url:https://api.deepseek.com}") String deepseekBaseUrl,
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.deepseek.chat-model.model-name:deepseek-chat}") String deepseekModel
    ) {
        if (deepseekApiKey == null || deepseekApiKey.isEmpty()) {
            return null;
        }
        return OpenAiChatModel.builder()
                .apiKey(deepseekApiKey)
                .baseUrl(deepseekBaseUrl)
                .modelName(deepseekModel)
                .build();
    }

    @Bean
    public StreamingChatModel deepseekStreamingChatModel(
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.deepseek.api-key:}") String deepseekApiKey,
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.deepseek.base-url:https://api.deepseek.com}") String deepseekBaseUrl,
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.deepseek.chat-model.model-name:deepseek-chat}") String deepseekModel
    ) {
        if (deepseekApiKey == null || deepseekApiKey.isEmpty()) {
            return null;
        }
        return OpenAiStreamingChatModel.builder()
                .apiKey(deepseekApiKey)
                .baseUrl(deepseekBaseUrl)
                .modelName(deepseekModel)
                .build();
    }

    // Zhipu (GLM) OpenAI-compatible
    @Bean
    public ChatModel zhipuChatModel(
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.zhipu.api-key:}") String apiKey,
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.zhipu.base-url:https://open.bigmodel.cn/api/paas/v4}") String baseUrl,
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.zhipu.chat-model.model-name:glm-4-flash}") String model
    ) {
        if (apiKey == null || apiKey.isEmpty()) {
            return null;
        }
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(model)
                .build();
    }

    @Bean
    public StreamingChatModel zhipuStreamingChatModel(
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.zhipu.api-key:}") String apiKey,
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.zhipu.base-url:https://open.bigmodel.cn/api/paas/v4}") String baseUrl,
            @org.springframework.beans.factory.annotation.Value("${langchain4j.openai.zhipu.chat-model.model-name:glm-4-flash}") String model
    ) {
        if (apiKey == null || apiKey.isEmpty()) {
            return null;
        }
        return OpenAiStreamingChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(model)
                .build();
    }
}
