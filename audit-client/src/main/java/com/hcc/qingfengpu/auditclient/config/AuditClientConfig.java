package com.hcc.qingfengpu.auditclient.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


@Configuration
public class AuditClientConfig {
    public static final Integer MAX_RESEND = 10;
    public static final Integer MAX_THREAD_NUM = 4;
    public static final Integer DEFAULT_LEASE_UNTIL = 30;
    public static final Integer DEFAULT_AUDIT_LIMIT =50;

    public static final String QUEUE_NANE = "audit.event";
    public static final String EXCHANGE_NAME = "audit.exchange";
    public static final String AUDIT_TOPIC = "audit.topic";

    public static final String ACK_EXCHANGE_NAME = "ack.audit.exchange";
    public static final String ACK_AUDIT_TOPIC = "ack.audit.";




    @Bean
    public ExecutorService auditExecutor() {
        return Executors.newFixedThreadPool(MAX_THREAD_NUM);
    }


    @Bean
    public TopicExchange auditAckExchange() {
        return new TopicExchange(
                ACK_EXCHANGE_NAME,
                true,
                false
        );
    }
}