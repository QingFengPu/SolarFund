package com.hcc.qingfengpu.gateway.filter;

import com.hcc.qingfengpu.common.dto.ModuleScope;
import com.hcc.qingfengpu.common.dto.UserInfo;
import com.hcc.qingfengpu.gateway.utils.JWTUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.server.authentication.AuthenticationWebFilter;
import org.springframework.security.web.server.authentication.ServerAuthenticationConverter;
import reactor.core.publisher.Mono;
import org.springframework.security.core.Authentication;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
public class AuthenticationFilter extends AuthenticationWebFilter {

    public AuthenticationFilter(JWTUtil jwtUtil) {
        super(createAuthenticationManager(jwtUtil));

        // 提取 Authorization 中的 Bearer Token
        setServerAuthenticationConverter(createTokenConverter());

        // 认证失败返回 401
        setAuthenticationFailureHandler((exchange, exception) -> {
            exchange.getExchange()
                    .getResponse()
                    .setStatusCode(HttpStatus.UNAUTHORIZED);

            return exchange.getExchange()
                    .getResponse()
                    .setComplete();
        });
    }

    /**
     * 提取 Token
     */
    private static ServerAuthenticationConverter createTokenConverter() {

        return exchange -> {
            String authorization = exchange.getRequest()
                    .getHeaders()
                    .getFirst(HttpHeaders.AUTHORIZATION);

            // 未携带 Token
            if (authorization == null) {
                return Mono.empty();
            }

            // Token 格式错误
            if (!authorization.startsWith("Bearer ")) {
                return Mono.error(
                        new BadCredentialsException("Token格式错误")
                );
            }

            String token = authorization.substring(7).trim();

            if (token.isEmpty()) {
                return Mono.error(
                        new BadCredentialsException("Token不能为空")
                );
            }

            return Mono.just(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            null, token
                    )
            );
        };
    }

    /**
     * JWT 认证
     */
    private static ReactiveAuthenticationManager createAuthenticationManager(
            JWTUtil jwtUtil) {

        return authentication -> Mono.<Authentication>fromCallable(() -> {

            String token = (String) authentication.getCredentials();

            Claims claims = jwtUtil.parseJWT(token);

            if (claims == null) {
                throw new BadCredentialsException("Token无效或已过期");
            }

            Long accountId = jwtUtil.getAccountId(claims);
            String displayName = jwtUtil.getDisplayName(claims);
            List<String> roleCodes = jwtUtil.getRoleCodes(claims);
            List<String> moduleScopesData = jwtUtil.getModuleScopesData(claims);

            if (roleCodes == null) {
                roleCodes = Collections.emptyList();
            }

            if (moduleScopesData == null) {
                moduleScopesData = Collections.emptyList();
            }

            // 解析模块范围数据
            List<ModuleScope> moduleScopes = parseModuleScopes(moduleScopesData);

            UserInfo principal = new UserInfo(
                    accountId,
                    displayName,
                    roleCodes,
                    moduleScopes
            );

            List<SimpleGrantedAuthority> authorities = new ArrayList<>();

            roleCodes.forEach(role ->
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role))
            );

            moduleScopes.forEach(scope ->
                    authorities.add(new SimpleGrantedAuthority("MODULE_" + scope.moduleCode()))
            );

            return new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    authorities
            );

        }).onErrorMap(exception -> {
            log.debug("JWT认证失败: {}", exception.getMessage());

            if (exception instanceof BadCredentialsException) {
                return exception;
            }

            return new BadCredentialsException("Token无效", exception);
        });
    }

    /**
     * 解析模块范围数据
     * 格式：["M04:REGION:10", "M07:STATION:25", "M01:PLATFORM"]
     */
    private static List<ModuleScope> parseModuleScopes(List<String> moduleScopesData) {
        return moduleScopesData.stream()
                .map(AuthenticationFilter::parseModuleScope)
                .toList();
    }

    /**
     * 解析单个模块范围
     * 格式：M04:REGION:10 或 M01:PLATFORM
     */
    private static ModuleScope parseModuleScope(String scopeStr) {
        String[] parts = scopeStr.split(":");
        if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid module scope: " + scopeStr);
        }

        String moduleCode = parts[0].trim();
        String scopeType = parts[1].trim();
        Long scopeId = parts.length > 2 ? Long.parseLong(parts[2].trim()) : null;

        return new ModuleScope(moduleCode, scopeType, scopeId);
    }
}