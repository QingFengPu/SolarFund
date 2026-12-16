package com.hcc.qingfengpu.auditclient.handle;


import com.hcc.qingfengpu.auditclient.config.AuditClientConfig;
import com.hcc.qingfengpu.auditclient.entity.AuditOutbox;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.ResultEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class OutboxPublisher {
    private final AuditOutboxService auditOutboxService;
    private final RabbitTemplate rabbitTemplate;
    private final ExecutorService auditExecutor;
    private final OutboxConfirmHandler outboxConfirmHandler;
    private final AuditClientConfig auditClientConfig;

    private final int FIVE_MINUTES = 5;

    @Scheduled(fixedDelay = FIVE_MINUTES,timeUnit = TimeUnit.SECONDS)
    public void dispatch() {
        System.out.println("执行了审计发送");
        // 1. 领取待投递记录
        List<AuditOutbox> list = auditOutboxService.getReadyOutbox(auditClientConfig.getDefaultAuditLimit());
        // 2. 多线程发送
        for (AuditOutbox outbox : list) {
            auditExecutor.submit(() -> {
                try {
                    // 1. 创建消息关联对象
                    String correlationId = outbox.getOutboxId() + ":" + HexFormat.of().formatHex(outbox.getLeaseToken());
                    CorrelationData correlationData = new CorrelationData(correlationId);

                    rabbitTemplate.convertAndSend(
                            auditClientConfig.getExchangeName(),
                            auditClientConfig.getQueueName(),
                            outbox.getPayload(),
                            correlationData
                    );
                    correlationData.getFuture().whenComplete(
                            (confirm, ex) ->
                                    outboxConfirmHandler.handleConfirm(
                                            correlationData,
                                            confirm,
                                            ex,
                                            outbox.getAttemptCount()
                                    )
                    );
                } catch (Exception e) {
                    throw new ServiceException(ResultEnum.AUDIT_SEND_ERROR);
                }
            });
        }
    }
}
