package com.hcc.qingfengpu.api.config;

import com.hcc.qingfengpu.common.constant.HeaderConstants;
import com.hcc.qingfengpu.common.dto.ModuleScope;
import com.hcc.qingfengpu.common.dto.UserInfo;
import com.hcc.qingfengpu.common.utils.UserContext;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FeignConfigTest {

    @AfterEach
    void clearUserContext() {
        UserContext.removeUser();
    }

    @Test
    void moduleScopeHeaderPreservesPermissionsAndScopeIds() {
        List<ModuleScope> scopes = List.of(
                new ModuleScope("M01", "PLATFORM", null),
                new ModuleScope("M02", "REGION", 10L),
                new ModuleScope("M07", "STATION", 25L)
        );
        UserContext.setUser(new UserInfo(1L, "operator", List.of("ADMIN"), scopes));
        RequestTemplate template = new RequestTemplate();

        new FeignConfig().userInfoRequestInterceptor().apply(template);

        var headerValues = template.headers().get(HeaderConstants.MODULE_SCOPES);
        assertThat(headerValues).containsExactly("M01:PLATFORM,M02:REGION:10,M07:STATION:25");
        List<ModuleScope> parsedScopes = Arrays.stream(headerValues.iterator().next().split(","))
                .map(ModuleScope::fromString)
                .toList();
        assertThat(parsedScopes).containsExactlyElementsOf(scopes);
        assertThat(new UserInfo(1L, "operator", List.of("ADMIN"), parsedScopes).hasModule("M01"))
                .isTrue();
    }
}
