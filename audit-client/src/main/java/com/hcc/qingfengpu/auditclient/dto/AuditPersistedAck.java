package com.hcc.qingfengpu.auditclient.dto;

import lombok.Data;


import java.time.LocalDateTime;

@Data
public class AuditPersistedAck {

    // 对应的 Outbox 主键
    private Long outboxId;

    // 原始事件唯一标识
    private String sourceEventKey;

    // 当前投递租约令牌
    private String leaseToken;
}