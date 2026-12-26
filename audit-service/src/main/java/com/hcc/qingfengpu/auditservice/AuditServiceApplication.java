package com.hcc.qingfengpu.auditservice;

import com.hcc.qingfengpu.auditclient.config.RabbitMQConfig;
import com.hcc.qingfengpu.common.config.MybatisPlusConfig;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@MapperScan({"com.hcc.qingfengpu.auditservice.mapper", "com.hcc.qingfengpu.auditclient.mapper"})
@SpringBootApplication(scanBasePackages = "com.hcc.qingfengpu")
public class AuditServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuditServiceApplication.class, args);
    }

}
