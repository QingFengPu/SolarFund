package com.hcc.qingfengpu.auditservice.utils;

import com.hcc.qingfengpu.auditservice.domain.vo.AuditVO;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.alibaba.nacos.common.utils.StringUtils;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.function.Function;

import static com.hcc.qingfengpu.common.constant.audit.AuditAction.*;

@Component
public class SummaryBuilder {
    private final Map<String, Function<AuditVO, String>> summaryMap =
            Map.ofEntries(
//                  用户模块
                    Map.entry(ACCOUNT_LOGIN, this::loginSummary),
                    Map.entry(ACCOUNT_REGISTER, this::registerSummary),
                    Map.entry(ACCOUNT_LOGOUT, this::logoutSummary),
                    Map.entry(ACCOUNT_UPDATE, this::updateSummary),
                    Map.entry(ACCOUNT_DISABLE, this::disableSummary),
                    Map.entry(ROLE_ASSIGN, this::roleAssignSummary),
                    Map.entry(ROLE_REVOKE, this::roleRevokeSummary),
                    Map.entry(SCOPE_CREATE, this::scopeCreateSummary),
                    Map.entry(SCOPE_REVOKE, this::scopeRevokeSummary),

                    // 公司电站模块
                    Map.entry(COMPANY_UPDATE, this::companyUpdateSummary),
                    Map.entry(COMPANY_CREATE, this::companyCreateSummary),
                    Map.entry(REGION_CREATE, this::regionCreateSummary),
                    Map.entry(REGION_UPDATE, this::regionUpdateSummary),
                    Map.entry(REGION_DISABLE, this::regionDisableSummary),
                    Map.entry(DUTY_ASSIGN, this::dutyAssignSummary),
                    Map.entry(DUTY_END, this::dutyEndSummary),
                    Map.entry(STATION_CREATE, this::stationCreateSummary),
                    Map.entry(STATION_UPDATE, this::stationUpdateSummary),
                    Map.entry(STATION_DISABLE, this::stationDisableSummary),
                    Map.entry(DEVICE_TRANSFER, this::deviceTransferSummary),
                    Map.entry(DEVICE_RETIRE, this::deviceRetireSummary),
                    Map.entry(DEVICE_DISABLE, this::deviceDisableSummary),
                    Map.entry(DEVICE_UPDATE, this::deviceUpdateSummary),
                    Map.entry(DEVICE_CREATE, this::deviceCreateSummary),
                    Map.entry(DEVICE_MODEL_CREATE, this::deviceModelCreateSummary),
                    Map.entry(DEVICE_MODEL_UPDATE, this::deviceModelUpdateSummary),
                    Map.entry(DEVICE_MODEL_DISABLE, this::deviceModelDisableSummary)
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

    // 公司电站模块
    private String companyUpdateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试修改公司信息失败，错误原因：" + audit.getReason();
        }
        return prefix + " 修改了某家公司的信息";
    }

    private String companyCreateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试创建公司失败，错误原因：" + audit.getReason();
        }
        return prefix + " 创建了公司";
    }

    private String regionCreateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试创建地区失败，错误原因：" + audit.getReason();
        }
        return prefix + " 创建了地区";
    }

    private String regionUpdateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试修改地区信息失败，错误原因：" + audit.getReason();
        }
        return prefix + " 修改了某个地区的信息";
    }

    private String regionDisableSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试停用地区失败，错误原因：" + audit.getReason();
        }
        return prefix + " 停用了某个地区";
    }

    private String dutyAssignSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试指派负责人失败，错误原因：" + audit.getReason();
        }
        return prefix + " 指派了负责人";
    }

    private String dutyEndSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试结束负责人任期失败，错误原因：" + audit.getReason();
        }
        return prefix + " 结束了某位负责人的任期";
    }

    private String stationCreateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试创建电站失败，错误原因：" + audit.getReason();
        }
        return prefix + " 创建了电站";
    }

    private String stationUpdateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试修改电站信息失败，错误原因：" + audit.getReason();
        }
        return prefix + " 修改了某座电站的信息";
    }

    private String stationDisableSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试停用电站失败，错误原因：" + audit.getReason();
        }
        return prefix + " 停用了某座电站";
    }

    private String deviceTransferSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试转移设备失败，错误原因：" + audit.getReason();
        }
        return prefix + " 转移了某台设备";
    }

    private String deviceRetireSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试退役设备失败，错误原因：" + audit.getReason();
        }
        return prefix + " 退役了某台设备";
    }

    private String deviceDisableSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试停用设备失败，错误原因：" + audit.getReason();
        }
        return prefix + " 停用了某台设备";
    }

    private String deviceUpdateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试修改设备信息失败，错误原因：" + audit.getReason();
        }
        return prefix + " 修改了某台设备的信息";
    }

    private String deviceCreateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试创建设备失败，错误原因：" + audit.getReason();
        }
        return prefix + " 创建了设备";
    }

    private String deviceModelCreateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试创建设备型号失败，错误原因：" + audit.getReason();
        }
        return prefix + " 创建了设备型号";
    }

    private String deviceModelUpdateSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试修改设备型号信息失败，错误原因：" + audit.getReason();
        }
        return prefix + " 修改了某个设备型号的信息";
    }

    private String deviceModelDisableSummary(AuditVO audit) {
        String prefix = getPrefix(audit);
        if (AuditResult.FAILED.equals(audit.getResult())) {
            return prefix + " 尝试停用设备型号失败，错误原因：" + audit.getReason();
        }
        return prefix + " 停用了某个设备型号";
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
