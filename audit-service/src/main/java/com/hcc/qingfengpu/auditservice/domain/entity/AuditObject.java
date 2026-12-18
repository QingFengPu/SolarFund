package com.hcc.qingfengpu.auditservice.domain.entity;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
* 审计对象引用表
* @TableName audit_object
*/
@Data
@TableName("audit_object")
public class AuditObject implements Serializable {

    /**
    * 审计对象引用编号
    */
    @TableId(value = "object_ref_id", type = IdType.AUTO)
    private Long objectRefId;
    /**
    * 关联的审计事件编号
    */
    private Long eventId;
    /**
    * 对象归属域
    */
    private String objectDomain;
    /**
    * 对象类型编码
    */
    private String objectType;
    /**
    * 对象稳定键
    */
    private String objectId;
    /**
    * 相关版本标识
    */
    private String versionRef;
    /**
    * 相关处置或操作记录标识
    */
    private String actionRef;

}
