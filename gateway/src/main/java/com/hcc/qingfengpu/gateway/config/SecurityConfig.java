package com.hcc.qingfengpu.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcc.qingfengpu.gateway.filter.AuthenticationFilter;
import com.hcc.qingfengpu.gateway.utils.JWTUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Spring Security 配置
 * 只负责 JWT 认证和白名单判断，不负责模块权限校验
 * 模块权限由下游服务通过 @RequireModule 注解自行校验
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JWTUtil jwtUtil;

    private final ObjectMapper objectMapper;

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http) {

        return http
                .cors(Customizer.withDefaults())
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)

                // 请求认证规则
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers(
                                jwtUtil.getWhiteList()
                                        .toArray(String[]::new)
                        ).permitAll()
                        .anyExchange().authenticated()
                )

                // JWT 认证过滤器
                .addFilterAt(
                        new AuthenticationFilter(jwtUtil,objectMapper),
                        SecurityWebFiltersOrder.AUTHENTICATION
                )
                .build();
    }
}
