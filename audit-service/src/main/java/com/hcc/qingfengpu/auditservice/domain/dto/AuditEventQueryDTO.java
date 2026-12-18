package com.hcc.qingfengpu.auditservice.domain.dto;
import com.hcc.qingfengpu.common.dto.PageDTO;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AuditEventQueryDTO {
    // 操作人账号 ID
    private Long accountId;
    // 操作人名称
    private String displayName;
    // 操作主体类型
    private String actorKind;
    // 来源业务域
    private String sourceDomain;
    // 模块编码
    private String moduleCode;
    // 操作动作编码
    private String action;
    // 操作结果
    private String result;
    // 开始时间
    private LocalDateTime occurredAtStart;
    // 结束时间
    private LocalDateTime occurredAtEnd;
    // 调用链追踪 ID
    private String traceId;
}