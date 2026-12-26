package com.hcc.qingfengpu.assetservice.config;

import com.hcc.qingfengpu.auditclient.config.AuditClientConfig;
import com.hcc.qingfengpu.common.constant.audit.AuditDomain;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuditAckRabbitConfig {
    public static final String ACK_QUEUE_NAME = "ack.audit.asset-service";
    public static final String ROUTING_KEY = AuditClientConfig.ACK_AUDIT_TOPIC + AuditDomain.ASSET_SERVICE;
    @Bean
    public Queue auditAckQueue() {
        return new Queue(
                ACK_QUEUE_NAME,
                true
        );
    }

    @Bean
    public Binding auditAckBinding(Queue auditAckQueue, TopicExchange auditAckExchange) {
        return BindingBuilder
                .bind(auditAckQueue)
                .to(auditAckExchange)
                .with(ROUTING_KEY);
    }
}
