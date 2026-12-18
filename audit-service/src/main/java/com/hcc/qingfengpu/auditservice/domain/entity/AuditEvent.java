package com.hcc.qingfengpu.auditservice.domain.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.io.Serializable;

import java.time.LocalDateTime;
import java.util.Date;


/**
* 操作审计事件表
* @TableName audit_event
*/
@Data
@TableName("audit_event")
public class AuditEvent implements Serializable {

    /**
    * 审计事件编号
    */
    @TableId(value = "event_id", type = IdType.AUTO)
    private Long eventId;
    /**
    * 调用链追踪标识
    */
    private String traceId;
    /**
    * 行为主体种类：ACCOUNT/SYSTEM/UNKNOWN
    */
    private String actorKind;
    /**
    * 账号编号，逻辑引用iam_account.account_id
    */
    private Long accountId;


    private String displayName;

    /**
    * 事件来源域：IAM/OPS/AUTH等
    */
    private String sourceDomain;
    /**
    * 所属业务模块
    */
    private String moduleCode;
    /**
    * 操作编码
    */
    private String action;
    /**
    * 操作发生时间
    */
    private LocalDateTime occurredAt;
    /**
    * 操作结果：SUCCESS/FAILED/DENIED
    */
    private String result;
    /**
    * 失败或拒绝原因码
    */
    private String reason;
    /**
    * 变更前脱敏摘要
    */

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object beforeSummary;
    /**
    * 变更后脱敏摘要
    */

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object afterSummary;
    /**
    * 源服务重试时沿用的幂等事件键
    */
    private byte[] sourceEventKey;

}
