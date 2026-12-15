package com.hcc.qingfengpu.auditclient.dto;

import lombok.Data;

@Data
public class AuditObjectMessage {

    // 对象所属业务域
    private String objectDomain;

    // 对象类型
    private String objectType;

    // 对象编号
    private String objectId;

    // 相关版本标识
    private String versionRef;

    // 相关处置或操作记录标识
    private String actionRef;
}