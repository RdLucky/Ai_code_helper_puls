package com.yupi.aicodehelper.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestUri = request.getRequestURI();
        System.out.println("JWT过滤器处理请求: " + requestUri);
        
        String token = null;
        
        // 优先从Authorization header获取token
        String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) {
            token = auth.substring(7);
            System.out.println("从header获取token: " + token.substring(0, Math.min(20, token.length())) + "...");
        }
        
        // 如果header中没有token，尝试从查询参数获取（用于SSE连接）
        if (token == null) {
            token = request.getParameter("token");
            if (token != null) {
                System.out.println("从查询参数获取token: " + token.substring(0, Math.min(20, token.length())) + "...");
            }
        }
        
        if (token != null) {
            try {
                Claims claims = jwtService.parseToken(token);
                String userId = claims.getSubject();
                System.out.println("Token解析成功，用户: " + userId);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        new User(userId, "", Collections.emptyList()), null, Collections.emptyList());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (Exception e) {
                System.out.println("Token解析失败: " + e.getMessage());
            }
        } else {
            System.out.println("未找到token");
        }
        filterChain.doFilter(request, response);
    }
}


