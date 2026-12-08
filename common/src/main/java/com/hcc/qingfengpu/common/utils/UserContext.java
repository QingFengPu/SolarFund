package com.hcc.qingfengpu.common.utils;

import com.hcc.qingfengpu.common.dto.ModuleScope;
import com.hcc.qingfengpu.common.dto.UserInfo;

import java.util.Collections;
import java.util.List;

/**
 * 用户上下文工具类
 * 基于 ThreadLocal 管理当前请求的用户信息
 */
public class UserContext {

    private static final ThreadLocal<UserInfo> USER_HOLDER = new ThreadLocal<>();

    /**
     * 设置当前线程的用户信息
     */
    public static void setUser(UserInfo user) {
        USER_HOLDER.set(user);
    }

    /**
     * 获取当前线程的用户信息
     */
    public static UserInfo getUser() {
        return USER_HOLDER.get();
    }

    /**
     * 获取当前用户的账号 ID
     *
     * @return 账号 ID，未登录时返回 null
     */
    public static Long getAccountId() {
        UserInfo user = USER_HOLDER.get();
        return user == null ? null : user.accountId();
    }

    public static String getTokenId() {
        UserInfo user = USER_HOLDER.get();
        return user == null ? null : user.tokenId();
    }

    /**
     * 获取当前用户的显示名称
     */
    public static String getDisplayName() {
        UserInfo user = USER_HOLDER.get();
        return user == null ? null : user.displayName();
    }

    /**
     * 获取当前用户的角色列表
     */
    public static List<String> getRoleCodes() {
        UserInfo user = USER_HOLDER.get();
        return user == null ? Collections.emptyList() : user.roleCodes();
    }

    /**
     * 判断当前用户是否有某个角色
     */
    public static boolean hasRole(String roleCode) {
        UserInfo user = USER_HOLDER.get();
        return user != null && user.hasRole(roleCode);
    }

    /**
     * 判断当前用户是否有某个模块的访问权限
     */
    public static boolean hasModule(String moduleCode) {
        UserInfo user = USER_HOLDER.get();
        return user != null && user.hasModule(moduleCode);
    }

    /**
     * 获取当前用户在某个模块的数据范围
     *
     * @param moduleCode 模块编码
     * @return ModuleScope 对象，不存在时返回 null
     */
    public static ModuleScope getModuleScope(String moduleCode) {
        UserInfo user = USER_HOLDER.get();
        return user == null ? null : user.getModuleScope(moduleCode);
    }

    /**
     * 获取当前用户的所有模块范围
     */
    public static List<ModuleScope> getModuleScopes() {
        UserInfo user = USER_HOLDER.get();
        return user == null ? Collections.emptyList() : user.moduleScopes();
    }

    /**
     * 要求用户已登录，未登录时抛出异常
     *
     * @return 当前用户信息
     * @throws IllegalStateException 用户未登录时抛出
     */
    public static UserInfo requireUser() {
        UserInfo user = USER_HOLDER.get();
        if (user == null) {
            throw new IllegalStateException("用户未登录");
        }
        return user;
    }

    /**
     * 清除当前线程的用户信息
     */
    public static void removeUser() {
        USER_HOLDER.remove();
    }
}