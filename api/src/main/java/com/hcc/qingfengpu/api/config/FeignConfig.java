package com.hcc.qingfengpu.api.config;

import com.hcc.qingfengpu.common.constant.HeaderConstants;
import com.hcc.qingfengpu.common.dto.ModuleScope;
import com.hcc.qingfengpu.common.utils.UserContext;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import feign.Logger;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

public class FeignConfig {
    @Bean
    public Logger.Level fullFeignLoggerLevel(){
        return Logger.Level.FULL;
    }

    @Bean
    public RequestInterceptor userInfoRequestInterceptor(){
        return template -> {
            Long userId = UserContext.getAccountId();
            String displayName = UserContext.getDisplayName();
            List<String> roleCodes =  UserContext.getRoleCodes();
            List<ModuleScope> moduleScopes = UserContext.getModuleScopes();
            if (userId != null) {
                template.header(HeaderConstants.ACCOUNT_ID, userId.toString());
                if (displayName != null && !displayName.isEmpty()) {
                    template.header(
                            HeaderConstants.DISPLAY_NAME,
                            "b64:" + Base64.getEncoder().encodeToString(displayName.getBytes(StandardCharsets.UTF_8))
                    );
                }
                template.header(HeaderConstants.ROLE_CODES, roleCodes);
                template.header(HeaderConstants.MODULE_SCOPES, moduleScopes.stream()
                                .map(scope -> scope.moduleCode() + ":" + scope.scopeType()
                                        + (scope.scopeId() == null ? "" : ":" + scope.scopeId()))
                                .collect(Collectors.joining(","))
                );
            }
        };
    }

}
