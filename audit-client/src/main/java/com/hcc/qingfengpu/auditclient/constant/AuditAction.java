package com.hcc.qingfengpu.auditclient.constant;

public final class AuditAction {

    private AuditAction() {
    }

    // 用户管理
    public static final String ACCOUNT_CREATE = "ACCOUNT_CREATE";
    public static final String ACCOUNT_UPDATE = "ACCOUNT_UPDATE";
    public static final String ACCOUNT_DISABLE = "ACCOUNT_DISABLE";

    // 角色管理
    public static final String ROLE_ASSIGN = "ROLE_ASSIGN";
    public static final String ROLE_REVOKE = "ROLE_REVOKE";

    // 权限范围管理
    public static final String SCOPE_CREATE = "SCOPE_CREATE";
    public static final String SCOPE_REVOKE = "SCOPE_REVOKE";

}