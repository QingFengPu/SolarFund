package com.hcc.qingfengpu.common.dto;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 用户上下文信息
 * 用于跨服务传递用户身份和权限信息
 */
public record UserInfo(
        Long accountId,
        String displayName,
        String tokenId,
        List<String> roleCodes,
        List<ModuleScope> moduleScopes
) implements Serializable {

    /**
     * 紧凑构造器：确保集合不为 null
     */
    public UserInfo {
        roleCodes = roleCodes == null ? Collections.emptyList() : List.copyOf(roleCodes);
        moduleScopes = moduleScopes == null ? Collections.emptyList() : List.copyOf(moduleScopes);
    }

    /**
     * 判断是否有某个模块的访问权限
     */
    public boolean hasModule(String moduleCode) {
        if (moduleCode == null || moduleCode.isBlank()) {
            return false;
        }
        return moduleScopes.stream()
                .anyMatch(scope -> moduleCode.equals(scope.moduleCode()));
    }

    /**
     * 获取某个模块的数据范围
     *
     * @param moduleCode 模块编码
     * @return ModuleScope 对象，不存在时返回 null
     */
    public ModuleScope getModuleScope(String moduleCode) {
        if (moduleCode == null || moduleCode.isBlank()) {
            return null;
        }
        return moduleScopes.stream()
                .filter(scope -> moduleCode.equals(scope.moduleCode()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断是否有某个角色
     */
    public boolean hasRole(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return false;
        }
        return roleCodes.contains(roleCode);
    }
}
