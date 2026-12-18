package com.hcc.qingfengpu.auditservice.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuditVO {
    // 审计事件 ID
    private Long eventId;
    // 操作发生时间
    private LocalDateTime occurredAt;
    // 操作主体类型
    private String actorKind;
    // 操作人账号 ID
    private Long accountId;
    // 操作人名称
    private String displayName;
    // 操作动作编码
    private String action;
    // 操作简述
    private String summary;
    // 操作结果
    private String result;
    // 失败原因
    private String reason;
    // 调用链追踪 ID
    private String traceId;
}
