package com.hcc.qingfengpu.auditclient.handle;

import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.stereotype.Component;

import java.util.HexFormat;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxConfirmHandler {

    private final AuditOutboxService auditOutboxService;

    public void handleConfirm(
            CorrelationData correlationData,
            CorrelationData.Confirm confirm,
            Throwable ex,
            int attemptCount
    ) {
        // 解析 Outbox ID 和租约令牌
        String[] parts = correlationData.getId().split(":");

        Long outboxId = Long.valueOf(parts[0]);
        byte[] leaseToken = HexFormat.of().parseHex(parts[1]);

        // 发送异常
        if (ex != null) {
            log.error("RabbitMQ 确认异常，Outbox ID：{}", outboxId, ex);
            retry(outboxId, leaseToken, attemptCount);
            return;
        }

        // 消息无法路由
        if (correlationData.getReturned() != null) {
            log.error("消息无法路由，Outbox ID：{}", outboxId);
            retry(outboxId, leaseToken, attemptCount);
            return;
        }
        // Broker 接收失败
        if (!confirm.ack()) {
            log.error("RabbitMQ 接收失败，Outbox ID：{}，原因：{}",
                    outboxId, confirm.reason());
            retry(outboxId, leaseToken, attemptCount);
            return;
        }
        log.info("RabbitMQ 已接收消息，Outbox ID：{}", outboxId);
    }

    private void retry(Long outboxId, byte[] leaseToken, int attemptCount) {
        auditOutboxService.retryOutbox(outboxId, leaseToken, attemptCount);
    }
}