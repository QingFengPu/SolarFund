package com.hcc.qingfengpu.auditclient.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
public class AuditEventMessage {

    // 事件来源业务域
    private String sourceDomain;

    // 事件幂等键，SHA-256 结果的 64 位十六进制字符串
    private String sourceEventKey;

    // 调用链追踪 ID
    private String traceId;

    // 操作主体类型
    private String actorKind;

    // 操作账号编号
    private Long accountId;

    // 所属业务模块，例如 M01
    private String moduleCode;

    // 操作编码
    private String action;

    private LocalDateTime occurredAt;

    // 操作结果
    private String result;

    // 失败或拒绝原因编码
    private String reasonCode;

    // 操作前数据摘要
    private Map<String, Object> beforeSummary;

    // 操作后数据摘要
    private Map<String, Object> afterSummary;

    // 本次操作涉及的业务对象
    private List<AuditObjectMessage> objects = new ArrayList<>();
}