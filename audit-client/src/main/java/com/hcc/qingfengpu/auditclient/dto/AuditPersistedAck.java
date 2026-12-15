package com.hcc.qingfengpu.auditclient.dto;

import lombok.Data;


import java.time.LocalDateTime;

@Data
public class AuditPersistedAck {

    private Integer schemaVersion = 1;

    private String sourceDomain;

    private String sourceEventKey;

    private Long outboxId;

    private String leaseToken;

    private LocalDateTime persistedAt;
}