package com.hcc.qingfengpu.usersservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@MapperScan({"com.hcc.qingfengpu.auditclient.mapper",
        "com.hcc.qingfengpu.usersservice.mapper"
})
@SpringBootApplication(scanBasePackages = "com.hcc.qingfengpu")
@EnableScheduling
public class UsersServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UsersServiceApplication.class, args);
    }

}
