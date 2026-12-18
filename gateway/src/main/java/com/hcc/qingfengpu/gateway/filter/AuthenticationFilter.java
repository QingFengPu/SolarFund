
package com.hcc.qingfengpu.gateway.filter;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import com.hcc.qingfengpu.common.dto.ModuleScope;
import com.hcc.qingfengpu.common.dto.UserInfo;
import com.hcc.qingfengpu.common.result.Result;
import com.hcc.qingfengpu.gateway.utils.JWTUtil;
import io.jsonwebtoken.Claims;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.server.authentication.AuthenticationWebFilter;
import org.springframework.security.web.server.authentication.ServerAuthenticationConverter;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Getter
@Slf4j
public class AuthenticationFilter extends AuthenticationWebFilter {

    private final JsonMapper jsonMapper;

    public AuthenticationFilter(JWTUtil jwtUtil, JsonMapper jsonMapper) {
        super(createAuthenticationManager(jwtUtil));
        this.jsonMapper = jsonMapper;

        // 提取Token
        setServerAuthenticationConverter(createTokenConverter());
        //处理异常
        setAuthenticationFailureHandler((webFilterExchange, exception) -> {
            ServerWebExchange exchange = webFilterExchange.getExchange();

            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            exchange.getResponse().getHeaders()
                    .setContentType(MediaType.APPLICATION_JSON);

            Result<Void> result = Result.fail("Token无效或已过期");

            try {
                byte[] bytes = jsonMapper.writeValueAsBytes(result);

                DataBuffer buffer = exchange.getResponse()
                        .bufferFactory()
                        .wrap(bytes);

                return exchange.getResponse().writeWith(Mono.just(buffer));
            } catch (JacksonException e) {
                return Mono.error(e);
            }
        });
    }

    /**
     * 提取 Token
     */
    private static ServerAuthenticationConverter createTokenConverter() {
        return exchange -> {
            String token = exchange.getRequest()
                    .getHeaders()
                    .getFirst(HttpHeaders.AUTHORIZATION);
            // 未携带 Token
            if (token == null) {
                return Mono.empty();
            }
            // 提取 Token
            if (token.startsWith("Bearer ")) {
                token = token.substring(7).trim();
            }
            if (token.isEmpty()) {
                return Mono.error(
                        new IllegalArgumentException("Token不能为空")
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
                throw new IllegalArgumentException("Token无效或已过期");
            }

            Long accountId = jwtUtil.getAccountId(claims);
            String displayName = jwtUtil.getDisplayName(claims);
            String tokenId = jwtUtil.getTokenId(claims);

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

            UsernamePasswordAuthenticationToken result = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    authorities
            );
            result.setDetails(tokenId);
            return result;

        }).onErrorResume(exception -> {
            log.debug("JWT认证失败: {}", exception.getMessage());
            return Mono.error(new IllegalArgumentException("Token无效或已过期"));
        });
    }

    /**
     * 解析模块范围数据
     */
    private static List<ModuleScope> parseModuleScopes(List<String> moduleScopesData) {
        return moduleScopesData.stream()
                .map(AuthenticationFilter::parseModuleScope)
                .toList();
    }

    /**
     * 解析单个模块范围
     */
    private static ModuleScope parseModuleScope(String scopeStr) {
        String[] parts = scopeStr.split(":");

        if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid module scope: " + scopeStr);
        }

        String moduleCode = parts[0].trim();
        String scopeType = parts[1].trim();
        Long scopeId = parts.length > 2
                ? Long.parseLong(parts[2].trim())
                : null;

        return new ModuleScope(moduleCode, scopeType, scopeId);
    }

}
