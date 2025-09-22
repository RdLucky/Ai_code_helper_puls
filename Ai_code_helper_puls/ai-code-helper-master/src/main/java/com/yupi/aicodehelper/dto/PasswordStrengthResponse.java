package com.yupi.aicodehelper.dto;

public record PasswordStrengthResponse(
    int strength,  // 密码强度：1-弱，2-中，3-强
    String level,  // 强度等级：weak, medium, strong
    String message // 提示信息
) {}

