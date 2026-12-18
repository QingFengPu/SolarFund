package com.hcc.qingfengpu.auditservice.domain.dto;

import com.hcc.qingfengpu.common.dto.PageDTO;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuditObjectQueryDTO {
    // 业务对象类型
    private String objectType;
    // 业务对象 ID
    private String objectId;
    // 操作开始时间
    private LocalDateTime occurredAtStart;
    // 操作结束时间
    private LocalDateTime occurredAtEnd;
    // 操作结果
    private String result;
    // 操作动作编码
    private String action;
}