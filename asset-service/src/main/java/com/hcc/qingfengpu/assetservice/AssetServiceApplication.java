package com.hcc.qingfengpu.assetservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@MapperScan({"com.hcc.qingfengpu.assetservice.mapper", "com.hcc.qingfengpu.auditclient.mapper"})
@SpringBootApplication(scanBasePackages = "com.hcc.qingfengpu")
@EnableScheduling
public class AssetServiceApplication {
    public static void main(String[] args) { SpringApplication.run(AssetServiceApplication.class, args); }
}
