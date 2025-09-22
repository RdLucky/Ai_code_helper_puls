package com.yupi.aicodehelper.service;

import com.yupi.aicodehelper.dto.PasswordStrengthResponse;
import com.yupi.aicodehelper.dto.RegisterRequest;
import com.yupi.aicodehelper.dto.RegisterResponse;
import com.yupi.aicodehelper.entity.User;
import com.yupi.aicodehelper.repository.UserRepository;
import com.yupi.aicodehelper.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserService {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    
    /**
     * 用户注册
     */
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        // 检查用户名是否已存在
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("用户名已存在");
        }
        
        // 验证密码基本要求（长度至少6位）
        if (request.password().length() < 6) {
            throw new IllegalArgumentException("密码长度至少需要6个字符");
        }
        
        // 验证密码强度（建议使用中等以上强度，但不强制要求）
        PasswordStrengthResponse strengthCheck = checkPasswordStrength(request.password());
        // 注释掉强制强度检查，允许用户使用较弱密码
        // if (strengthCheck.strength() < 2) {
        //     throw new IllegalArgumentException("密码强度不足：" + strengthCheck.message());
        // }
        
        // 创建新用户
        User user = new User();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        
        User savedUser = userRepository.save(user);
        
        // 生成JWT token
        Map<String, Object> claims = new HashMap<>();
        String token = jwtService.generateToken(savedUser.getUsername(), claims);
        
        return new RegisterResponse("注册成功", token, savedUser.getUsername());
    }
    
    /**
     * 检查用户名是否可用
     */
    public boolean isUsernameAvailable(String username) {
        return !userRepository.existsByUsername(username);
    }
    
    /**
     * 检查密码强度
     */
    public PasswordStrengthResponse checkPasswordStrength(String password) {
        if (password == null || password.isEmpty()) {
            return new PasswordStrengthResponse(0, "weak", "密码不能为空");
        }
        
        int strength = 0;
        String level;
        String message;
        
        // 长度检查
        if (password.length() >= 8) {
            strength++;
        }
        
        // 包含小写字母
        if (Pattern.compile("[a-z]").matcher(password).find()) {
            strength++;
        }
        
        // 包含大写字母
        if (Pattern.compile("[A-Z]").matcher(password).find()) {
            strength++;
        }
        
        // 包含数字
        if (Pattern.compile("[0-9]").matcher(password).find()) {
            strength++;
        }
        
        // 包含特殊字符
        if (Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]").matcher(password).find()) {
            strength++;
        }
        
        // 根据强度评分确定等级和消息
        if (strength <= 2) {
            level = "weak";
            message = generateWeakPasswordMessage(password);
        } else if (strength <= 3) {
            level = "medium";
            message = generateMediumPasswordMessage(password);
        } else {
            level = "strong";
            message = "密码强度很好";
        }
        
        return new PasswordStrengthResponse(Math.min(strength, 3), level, message);
    }
    
    private String generateWeakPasswordMessage(String password) {
        StringBuilder message = new StringBuilder("密码强度较弱，建议");
        
        if (password.length() < 8) {
            message.append("至少8个字符");
        }
        if (!Pattern.compile("[a-z]").matcher(password).find()) {
            message.append("包含小写字母");
        }
        if (!Pattern.compile("[A-Z]").matcher(password).find()) {
            message.append("包含大写字母");
        }
        if (!Pattern.compile("[0-9]").matcher(password).find()) {
            message.append("包含数字");
        }
        
        return message.toString();
    }
    
    private String generateMediumPasswordMessage(String password) {
        if (!Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]").matcher(password).find()) {
            return "密码强度中等，建议添加特殊字符以增强安全性";
        }
        return "密码强度中等";
    }
}
