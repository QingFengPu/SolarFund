package com.hcc.qingfengpu.auditservice.utils;

import com.hcc.qingfengpu.auditservice.domain.vo.AuditVO;
import com.hcc.qingfengpu.common.constant.audit.AuditAction;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.alibaba.nacos.common.utils.StringUtils;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.function.Function;

@Component
public class SummaryBuilder {
    private final Map<String, Function<AuditVO, String>> summaryMap =
            Map.of(
                    AuditAction.ACCOUNT_LOGIN, this::loginSummary,
                    AuditAction.ACCOUNT_REGISTER, this::registerSummary,
                    AuditAction.ACCOUNT_LOGOUT, this::logoutSummary,
                    AuditAction.ACCOUNT_UPDATE, this::updateSummary,
                    AuditAction.ACCOUNT_DISABLE, this::disableSummary,
                    AuditAction.ROLE_ASSIGN, this::roleAssignSummary,
                    AuditAction.ROLE_REVOKE, this::roleRevokeSummary,
                    AuditAction.SCOPE_CREATE, this::scopeCreateSummary,
                    AuditAction.SCOPE_REVOKE, this::scopeRevokeSummary
            );

    public String getSummary(AuditVO audit) {
        Function<AuditVO, String> function = summaryMap.get(audit.getAction());
        if (function == null) {
            return audit.getDisplayName() + "执行了操作：" + audit.getAction();
        }
        return function.apply(audit);
    }

    private String loginSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试登录系统，错误原因：" + audit.getReason();
        }
        return prefix + " 登录了系统";
    }

    private String registerSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试注册账号失败，错误原因：" + audit.getReason();
        }

        return prefix + " 注册了账号";
    }

    private String logoutSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试退出系统失败，错误原因：" + audit.getReason();
        }
        return prefix + " 退出了系统";
    }

    private String updateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试修改用户信息失败，错误原因：" + audit.getReason();
        }
        return prefix + " 修改了某位用户的信息";
    }

    private String disableSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试禁用账号失败，错误原因：" + audit.getReason();
        }
        return prefix + " 禁用了某位用户的账号";
    }

    private String roleAssignSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试分配角色失败，错误原因：" + audit.getReason();
        }
        return prefix + " 分配了某位用户的角色";
    }

    private String roleRevokeSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试撤销角色失败，错误原因：" + audit.getReason();
        }
        return prefix + " 撤销了某位用户的角色";
    }

    private String scopeCreateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试创建数据权限范围失败，错误原因：" + audit.getReason();
        }
        return prefix + " 创建了某位用户的数据权限范围";
    }

    private String scopeRevokeSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试撤销数据权限范围失败，错误原因：" + audit.getReason();
        }
        return prefix + " 撤销了某位用户的数据权限范围";
    }



    private String getPrefix(AuditVO audit) {
        String displayName = audit.getDisplayName();
        if(!StringUtils.hasText(displayName)){
            displayName = "未知用户";
        }
        String prefix = "【"+audit.getActorKind()+"】:"+displayName + "于" + audit.getOccurredAt();
        return prefix;
    }
}