package com.hcc.qingfengpu.auditservice;

import com.hcc.qingfengpu.auditclient.config.RabbitMQConfig;
import com.hcc.qingfengpu.common.config.MybatisPlusConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
//解决扫不到包
@Import({RabbitMQConfig.class, MybatisPlusConfig.class})
public class AuditServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuditServiceApplication.class, args);
    }

}
