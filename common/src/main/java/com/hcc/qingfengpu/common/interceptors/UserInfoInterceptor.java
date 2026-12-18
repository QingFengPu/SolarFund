package com.hcc.qingfengpu.common.interceptors;

import com.hcc.qingfengpu.common.dto.ModuleScope;
import com.hcc.qingfengpu.common.dto.UserInfo;
import com.hcc.qingfengpu.common.exception.ForbiddenException;
import com.hcc.qingfengpu.common.utils.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static com.hcc.qingfengpu.common.constant.HeaderConstants.*;

/**
 * 用户信息拦截器
 * 从请求头读取网关注入的用户上下文，并设置到 ThreadLocal
 */
@Slf4j
public class UserInfoInterceptor implements HandlerInterceptor {



    @Override
    public boolean preHandle(HttpServletRequest request,
                             @NonNull HttpServletResponse response,
                             @NonNull Object handler) {

        String accountIdStr = request.getHeader(ACCOUNT_ID);

        // 允许未认证的请求通过
        if (accountIdStr == null || accountIdStr.isBlank()) {
            return true;
        }

        try {
            Long accountId = Long.parseLong(accountIdStr);
            String displayName = decodeDisplayName(request.getHeader(DISPLAY_NAME));
            List<String> roleCodes = parseRoleCodes(request.getHeader(ROLE_CODES));
            List<ModuleScope> moduleScopes = parseModuleScopes(request.getHeader(MODULE_SCOPES));

            UserInfo user = new UserInfo(accountId, displayName, roleCodes, moduleScopes);

            UserContext.setUser(user);

            return true;

        } catch (Exception e) {
            log.error("解析用户上下文失败: accountId={}", accountIdStr, e);
            throw new ForbiddenException(e.getMessage());
        }
    }

    private String decodeDisplayName(String encodedDisplayName) {
        if (encodedDisplayName == null || encodedDisplayName.isBlank()) {
            return encodedDisplayName;
        }
        if (!encodedDisplayName.startsWith("b64:")) {
            return encodedDisplayName;
        }
        try {
            return new String(
                    Base64.getDecoder().decode(encodedDisplayName.substring(4)),
                    StandardCharsets.UTF_8
            );
        } catch (IllegalArgumentException ex) {
            return encodedDisplayName;
        }
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request,
                                @NonNull HttpServletResponse response,
                                @NonNull Object handler,
                                Exception ex) {

        UserContext.removeUser();
    }

    /**
     * 解析角色编码
     * 格式：ADMIN,OPERATOR
     */
    private List<String> parseRoleCodes(String roleCodesStr) {
        if (roleCodesStr == null || roleCodesStr.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(roleCodesStr.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /**
     * 解析模块范围
     * 格式：M04:REGION:10,M07:STATION:25,M01:PLATFORM
     */
    private List<ModuleScope> parseModuleScopes(String moduleScopesStr) {
        if (moduleScopesStr == null || moduleScopesStr.isBlank()) {
            return Collections.emptyList();
        }

        return Arrays.stream(moduleScopesStr.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(ModuleScope::fromString)
                .toList();
    }
}
