package com.hcc.qingfengpu.auditclient.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
public class AuditEventMessage {

    // 调用链追踪 ID
    private String traceId;

    // 操作主体类型
    private String actorKind;

    // 操作账号编号
    private Long accountId;

    private String displayName;
    // 事件来源业务域
    private String sourceDomain;

    // 所属业务模块，例如 M01
    private String moduleCode;

    // 操作编码
    private String action;

    private LocalDateTime occurredAt;

    // 操作结果
    private String result;

    // 失败或拒绝原因
    private String reason;

    // 操作前数据摘要
    private Map<String, Object> beforeSummary;

    // 操作后数据摘要
    private Map<String, Object> afterSummary;

    // 事件幂等键，SHA-256 结果的 64 位十六进制字符串
    private String sourceEventKey;

    // Outbox 主键
    private Long outboxId;

    // 当前投递租约令牌
    private String leaseToken;

    // 本次操作涉及的业务对象
    private List<AuditObjectMessage> objects = new ArrayList<>();
}