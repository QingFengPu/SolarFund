package com.hcc.qingfengpu.assetservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@EnableFeignClients(basePackages = "com.hcc.qingfengpu.api.client")
@MapperScan({"com.hcc.qingfengpu.assetservice.mapper", "com.hcc.qingfengpu.auditclient.mapper"})
@SpringBootApplication(scanBasePackages = "com.hcc.qingfengpu")


public class AssetServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AssetServiceApplication.class, args);
    }
}
