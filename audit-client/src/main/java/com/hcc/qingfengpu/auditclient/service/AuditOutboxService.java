package com.hcc.qingfengpu.auditclient.service;

import com.hcc.qingfengpu.auditclient.dto.AuditEventMessage;
import com.hcc.qingfengpu.auditclient.dto.AuditPersistedAck;
import com.hcc.qingfengpu.auditclient.entity.AuditOutbox;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
* @author hcc64
* @description 针对表【audit_outbox(待投递审计事件表)】的数据库操作Service
* @createDate 2026-12-15 19:38:34
*/
public interface AuditOutboxService extends IService<AuditOutbox> {

    // 正常保存，加入当前业务事务
    @Transactional(rollbackFor = Exception.class)
    void saveEvent(AuditEventMessage message);

    // 失败审计，使用独立事务
    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            rollbackFor = Exception.class
    )
    void saveFailureEvent(AuditEventMessage message);

    @Transactional
    List<AuditOutbox> getReadyOutbox(int limit);

    void retryOutbox(Long outboxId, byte[] leaseToken, int attemptCount);

    void handlePersistedAck(AuditPersistedAck ack);
}
