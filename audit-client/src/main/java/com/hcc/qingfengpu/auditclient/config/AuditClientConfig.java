package com.hcc.qingfengpu.auditclient.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Data
@Configuration
@ConfigurationProperties(prefix = "audit.client")
public class AuditClientConfig {

    private Integer maxThreadNum;
    private Integer defaultLeaseUntil;
    private Integer defaultAuditLimit;
    private String queueName;
    private String exchangeName;
    private Integer maxResend;

    @Bean
    public ExecutorService auditExecutor() {
        return Executors.newFixedThreadPool(maxThreadNum);
    }
}