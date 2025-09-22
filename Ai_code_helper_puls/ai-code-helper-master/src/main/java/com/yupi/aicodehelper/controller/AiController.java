package com.yupi.aicodehelper.controller;

import com.yupi.aicodehelper.ai.AiCodeHelperService;
import com.yupi.aicodehelper.memory.ChatMemoryProvider;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    @Qualifier("aiCodeHelperServiceQwen")
    private AiCodeHelperService aiCodeHelperServiceQwen;

    @Autowired(required = false)
    @Qualifier("aiCodeHelperServiceDeepseek")
    private AiCodeHelperService aiCodeHelperServiceDeepseek;

    @Autowired(required = false)
    @Qualifier("aiCodeHelperServiceZhipu")
    private AiCodeHelperService aiCodeHelperServiceZhipu;

    @Autowired
    private ChatMemoryProvider chatMemoryProvider;

    @GetMapping("/test")
    public String testAi() {
        try {
            System.out.println("测试AI服务...");
            String result = aiCodeHelperServiceQwen.chat("你好");
            System.out.println("AI测试结果: " + result);
            return "AI服务正常: " + result;
        } catch (Exception e) {
            System.err.println("AI服务测试失败: " + e.getMessage());
            e.printStackTrace();
            return "AI服务异常: " + e.getMessage();
        }
    }

    @GetMapping("/test/redis")
    public String testRedis() {
        try {
            // 测试Redis连接
            chatMemoryProvider.getRedisTemplate().opsForValue().set("test:key", "test:value");
            String value = chatMemoryProvider.getRedisTemplate().opsForValue().get("test:key");
            
            return "Redis测试成功: " + value;
        } catch (Exception e) {
            return "Redis测试失败: " + e.getMessage();
        }
    }

    @GetMapping("/history")
    public List<ChatHistoryResponse> getChatHistory() {
        try {
            // 获取当前用户
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                return List.of();
            }
            
            User user = (User) authentication.getPrincipal();
            String userId = user.getUsername();
            System.out.println("获取聊天历史: userId=" + userId);
            
            // 创建聊天记忆实例来获取历史
            var chatMemory = chatMemoryProvider.createChatMemory(userId, 50); // 获取更多历史记录
            var messages = chatMemory.messages();
            
            List<ChatHistoryResponse> history = new ArrayList<>();
            for (var message : messages) {
                String role = switch (message.type()) {
                    case SYSTEM -> "system";
                    case USER -> "user"; 
                    case AI -> "assistant";
                    default -> "user";
                };
                
                // 跳过系统消息，只返回用户和AI的对话
                if (!"system".equals(role)) {
                    String content = getMessageText(message);
                    history.add(new ChatHistoryResponse(role, content));
                }
            }
            
            System.out.println("返回聊天历史: " + history.size() + " 条记录");
            return history;
            
        } catch (Exception e) {
            System.err.println("获取聊天历史失败: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    @DeleteMapping("/history")
    public String clearChatHistory() {
        try {
            // 获取当前用户
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                return "未认证";
            }
            
            User user = (User) authentication.getPrincipal();
            String userId = user.getUsername();
            System.out.println("清除聊天历史: userId=" + userId);
            
            // 创建聊天记忆实例来清除历史
            var chatMemory = chatMemoryProvider.createChatMemory(userId, 10);
            chatMemory.clear();
            
            return "聊天历史已清除";
            
        } catch (Exception e) {
            System.err.println("清除聊天历史失败: " + e.getMessage());
            return "清除失败: " + e.getMessage();
        }
    }

    /**
     * 获取消息文本内容
     */
    private String getMessageText(dev.langchain4j.data.message.ChatMessage message) {
        try {
            switch (message.type()) {
                case SYSTEM:
                    dev.langchain4j.data.message.SystemMessage systemMsg = (dev.langchain4j.data.message.SystemMessage) message;
                    return systemMsg.text();
                case USER:
                    dev.langchain4j.data.message.UserMessage userMsg = (dev.langchain4j.data.message.UserMessage) message;
                    return extractUserMessageText(userMsg);
                case AI:
                    dev.langchain4j.data.message.AiMessage aiMsg = (dev.langchain4j.data.message.AiMessage) message;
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
    private String extractUserMessageText(dev.langchain4j.data.message.UserMessage userMsg) {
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

    /**
     * 聊天历史响应DTO
     */
    public static class ChatHistoryResponse {
        public String role;
        public String content;
        
        public ChatHistoryResponse(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    @GetMapping("/chat")
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam String message,
            @RequestParam(required = false, defaultValue = "qwen") String provider
    ) {
        System.out.println("收到聊天请求: message=" + message + ", provider=" + provider);
        
        // 从Security Context获取当前用户ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            System.out.println("错误: 未找到认证信息");
            return Flux.error(new RuntimeException("未认证"));
        }
        
        User user = (User) authentication.getPrincipal();
        String userId = user.getUsername();
        System.out.println("当前用户: " + userId);
        
        // 使用userId的hashCode作为memoryId
        int memoryId = userId.hashCode();
        System.out.println("用户: " + userId + ", memoryId: " + memoryId);
        
        AiCodeHelperService service = switch (provider.toLowerCase()) {
            case "deepseek" -> aiCodeHelperServiceDeepseek != null ? aiCodeHelperServiceDeepseek : aiCodeHelperServiceQwen;
            case "zhipu" -> aiCodeHelperServiceZhipu != null ? aiCodeHelperServiceZhipu : aiCodeHelperServiceQwen;
            default -> aiCodeHelperServiceQwen;
        };
        
        System.out.println("使用AI服务: " + service.getClass().getSimpleName());
        
        try {
            System.out.println("开始调用chatStream方法...");
            Flux<String> chatFlux = service.chatStream(memoryId, message);
            System.out.println("chatStream方法调用成功，返回Flux");
            return chatFlux
                .doOnNext(chunk -> System.out.println("AI响应: " + chunk))
                .doOnError(error -> System.out.println("AI响应错误: " + error.getMessage()))
                .doFinally(signalType -> {
                    System.out.println("聊天流结束: " + signalType);
                })
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build());
        } catch (Exception e) {
            System.err.println("调用chatStream时发生异常: " + e.getMessage());
            e.printStackTrace();
            return Flux.error(e);
        }
    }
}
