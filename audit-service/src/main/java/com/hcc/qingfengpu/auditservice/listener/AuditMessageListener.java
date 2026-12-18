package com.hcc.qingfengpu.auditservice.listener;

import com.hcc.qingfengpu.auditclient.config.AuditClientConfig;
import com.hcc.qingfengpu.auditclient.dto.AuditEventMessage;
import com.hcc.qingfengpu.auditservice.service.AuditEventService;
import com.hcc.qingfengpu.auditservice.service.impl.AuditEventServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuditMessageListener {
    private final AuditEventService auditEventService;
    @RabbitListener(queues = AuditClientConfig.QUEUE_NANE)
    public void receive(AuditEventMessage message) {
//        log.info("接收成功{}",message.getDisplayName());
        auditEventService.saveEvent(message);
    }
}
