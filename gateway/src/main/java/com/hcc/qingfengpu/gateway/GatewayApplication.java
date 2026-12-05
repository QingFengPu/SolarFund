package com.hcc.qingfengpu.gateway;

import com.alibaba.druid.spring.boot4.autoconfigure.DruidDataSourceAutoConfigure;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.context.annotation.Bean;

@EnableDiscoveryClient
@SpringBootApplication(exclude = {
        DataSourceAutoConfiguration.class,
        DruidDataSourceAutoConfigure.class
})
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }


    @Bean
    public CommandLineRunner printRoutes(RouteDefinitionLocator locator) {
        return args -> {
            System.out.println("========== 网关当前加载的路由 ==========");
            locator.getRouteDefinitions()
                    .subscribe(route -> System.out.println("Route ID: " + route.getId() + " -> URI: " + route.getUri()));
            System.out.println("========================================");
        };
    }

}
