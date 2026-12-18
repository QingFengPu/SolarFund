package com.hcc.qingfengpu.gateway.filter;

import com.hcc.qingfengpu.common.dto.ModuleScope;
import com.hcc.qingfengpu.common.dto.UserInfo;
import com.hcc.qingfengpu.common.exception.UnauthorizedException;
import com.hcc.qingfengpu.common.utils.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;
import java.util.stream.Collectors;
import static com.hcc.qingfengpu.common.constant.HeaderConstants.*;
import static com.hcc.qingfengpu.common.constant.RedisConstants.DISABLE_TOKEN_ID;

/**
 * 用户上下文过滤器
 * 将认证后的用户信息注入到请求头，供下游服务使用
 * 同时清除客户端可能伪造的内部请求头，确保安全性
 * 在请求完成后清理 ThreadLocal，防止线程池复用时信息泄露
 */
@Slf4j
@Component
public class UserContextFilter implements GlobalFilter, Ordered {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 内部请求头集合，需要在网关层清除以防止客户端伪造
     */
    private static final Set<String> INTERNAL_HEADERS = Set.of(
            ACCOUNT_ID,
            DISPLAY_NAME,
            ROLE_CODES,
            MODULE_SCOPES
    );

    @Override
    public Mono<Void> filter(@NonNull ServerWebExchange exchange, GatewayFilterChain chain) {
        return ReactiveSecurityContextHolder.getContext()
                .flatMap(context -> {
                    var authentication = context.getAuthentication();

                    if (authentication == null || !authentication.isAuthenticated()) {
                        // 未认证的请求（白名单路径）直接放行
                        return chain.filter(exchange);
                    }

                    Object principal = authentication.getPrincipal();

                    if (!(principal instanceof UserInfo user)) {
                        return chain.filter(exchange);
                    }
                    String tokenId = authentication.getDetails() instanceof String value ? value : null;
                    Object temp = tokenId == null ? null : redisTemplate.opsForValue().get(DISABLE_TOKEN_ID + tokenId);
                    if (temp != null) {
                        return Mono.error(
                                new UnauthorizedException("Token无效或已过期")
                        );
                    }

                    // 设置用户信息到 ThreadLocal（供下游服务访问）
                    UserContext.setUser(user);

                    // 序列化角色编码：ADMIN,OPERATOR
                    String roleCodesStr = String.join(",", user.roleCodes());

                    // 序列化模块范围：M04:REGION:10,M07:STATION:25
                    String moduleScopesStr = user.moduleScopes().stream()
                            .map(scope -> scope.moduleCode() + ":"
                                    + scope.scopeType() + ":"
                                    + scope.scopeId())
                            .collect(Collectors.joining(","));

                    // 构建请求构造器，先清除客户端可能伪造的内部请求头
                    ServerHttpRequest.Builder requestBuilder = exchange.getRequest().mutate();

                    // 清除所有内部请求头，防止客户端伪造
                    INTERNAL_HEADERS.forEach(headerName ->
                        requestBuilder.headers(headers -> headers.remove(headerName))
                    );

                    // 注入真实的用户上下文到请求头
                    ServerHttpRequest mutatedRequest = requestBuilder
                            .header(ACCOUNT_ID, String.valueOf(user.accountId()))
                            .header(DISPLAY_NAME, encodeDisplayName(user.displayName()))
                            .header(ROLE_CODES, roleCodesStr)
                            .header(MODULE_SCOPES, moduleScopesStr)
                            .build();

                    // 在响应返回时清理 ThreadLocal，防止线程池复用时信息泄露
                    return chain.filter(exchange.mutate().request(mutatedRequest).build())
                            .doFinally(signalType -> UserContext.removeUser());
                })
                .switchIfEmpty(chain.filter(exchange));  // 未认证的请求直接放行
    }

    @Override
    public int getOrder() {
        // 在路由转发之前执行，但在认证之后
        return Ordered.LOWEST_PRECEDENCE - 1;
    }

    private String encodeDisplayName(String displayName) {
        if (displayName == null || displayName.isEmpty()) {
            return "";
        }
        return "b64:" + Base64.getEncoder().encodeToString(displayName.getBytes(StandardCharsets.UTF_8));
    }
}
