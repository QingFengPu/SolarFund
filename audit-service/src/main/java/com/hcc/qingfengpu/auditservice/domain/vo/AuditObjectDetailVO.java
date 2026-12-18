package com.hcc.qingfengpu.auditservice.domain.vo;

import lombok.Data;

@Data
public class AuditObjectDetailVO {

    private String objectDomain;
    // 业务对象类型
    private String objectType;
    // 业务对象 ID
    private String objectId;
//  如果存在版本
    private String versionRef;
}