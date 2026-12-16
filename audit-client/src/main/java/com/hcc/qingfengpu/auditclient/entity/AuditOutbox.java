package com.hcc.qingfengpu.auditclient.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
* 待投递审计事件表
* @TableName audit_outbox
*/
@Data
@TableName("audit_outbox")
public class AuditOutbox implements Serializable {

    /**
    * 待投递记录编号
    */
    @TableId(value = "outbox_id", type = IdType.AUTO)
    private Long outboxId;
    /**
    * 待投递事件及对象引用的版本化数据
    */
    private String payload;
    /**
    * 进入待投递队列的时间
    */
    private LocalDateTime createdAt;
    /**
    * 下次允许发送的时间
    */
    private LocalDateTime  nextAttemptAt;
    /**
    * 任务已被领取次数
    */
    private Integer attemptCount;
    /**
    * 当前投递租约过期时间
    */
    private LocalDateTime  leaseUntil;
    /**
    * 审计数据确认入库的时间
    */
    private LocalDateTime  sentAt;
    /**
    * 幂等事件键
    */
    private byte[] sourceEventKey;
    /**
    * 当前投递任务持有令牌
    */
    private byte[] leaseToken;

}
