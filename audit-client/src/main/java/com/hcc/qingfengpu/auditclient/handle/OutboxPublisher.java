package com.hcc.qingfengpu.auditclient.handle;


import com.hcc.qingfengpu.auditclient.config.AuditClientConfig;
import com.hcc.qingfengpu.auditclient.dto.AuditEventMessage;
import com.hcc.qingfengpu.auditclient.entity.AuditOutbox;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.common.exception.AuditAckException;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.ResultEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {
    private final AuditOutboxService auditOutboxService;
    private final RabbitTemplate rabbitTemplate;
    private final ExecutorService auditExecutor;
    private final OutboxConfirmHandler outboxConfirmHandler;

    private final JsonMapper jsonMapper;

    private static  final int FIVE_SECONDS = 30;

    @Scheduled(fixedDelay = FIVE_SECONDS,timeUnit = TimeUnit.SECONDS)
    public void dispatch() {
        System.out.println("执行了审计发送");
        // 1. 领取待投递记录
        List<AuditOutbox> list = auditOutboxService.getReadyOutbox(AuditClientConfig.DEFAULT_AUDIT_LIMIT);
        // 2. 多线程发送
        for (AuditOutbox outbox : list) {
            auditExecutor.submit(() -> {
                try {
                    // 1. 创建消息关联对象
                    String correlationId = outbox.getOutboxId() + ":" + HexFormat.of().formatHex(outbox.getLeaseToken());
                    CorrelationData correlationData = new CorrelationData(correlationId);

                    AuditEventMessage message = jsonMapper.readValue(
                            outbox.getPayload(),
                            AuditEventMessage.class
                    );
                    message.setOutboxId(outbox.getOutboxId());
                    message.setLeaseToken(HexFormat.of().formatHex(outbox.getLeaseToken()));

                    String displayName = message.getDisplayName();

                    rabbitTemplate.convertAndSend(
                            AuditClientConfig.EXCHANGE_NAME,
                            AuditClientConfig.AUDIT_TOPIC,
                            message,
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
                    throw new AuditAckException(ResultEnum.AUDIT_SEND_ERROR);
                }
            });
        }
    }
}
