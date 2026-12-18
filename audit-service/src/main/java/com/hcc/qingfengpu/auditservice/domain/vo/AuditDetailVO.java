package com.hcc.qingfengpu.auditservice.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class AuditDetailVO {
    // 审计事件 ID
    private Long eventId;
    // 调用链追踪 ID
    private String traceId;
    // 操作主体类型
    private String actorKind;
    // 操作人账号 ID
    private Long accountId;
    // 操作人名称
    private String displayName;
    // 来源业务域
    private String sourceDomain;
    // 模块编码
    private String moduleCode;
    // 操作动作编码
    private String action;
    // 操作简述
    private String summary;
    // 操作发生时间
    private LocalDateTime occurredAt;
    // 操作结果
    private String result;
    // 操作原因
    private String reason;
    // 操作前摘要
    private String beforeSummary;
    // 操作后摘要
    private String afterSummary;
    // 原始事件唯一标识
    private String sourceEventKey;
    // 关联业务对象列表
    private List<AuditObjectDetailVO> objects;
}
