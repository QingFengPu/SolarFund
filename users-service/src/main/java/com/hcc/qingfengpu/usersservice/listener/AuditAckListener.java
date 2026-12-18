package com.hcc.qingfengpu.usersservice.listener;

import com.hcc.qingfengpu.auditclient.dto.AuditPersistedAck;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.usersservice.config.AuditAckRabbitConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class AuditAckListener {

    private final AuditOutboxService auditOutboxService;

    @RabbitListener(queues = AuditAckRabbitConfig.ACK_QUEUE_NAME)
    public void receive(AuditPersistedAck ack) {
        auditOutboxService.handlePersistedAck(ack);
        log.info("审计数据入库确认成功，outboxId={}", ack.getOutboxId());
    }
}
