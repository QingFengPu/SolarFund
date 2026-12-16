package com.hcc.qingfengpu.auditclient.config;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// 用于 RabbitTemplate 中对象自动转换成 JSON
@Slf4j
@Configuration
public class RabbitMQConfig {

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public BeanPostProcessor rabbitTemplatePostProcessor() {
        return new BeanPostProcessor() {

            @Override
            public Object postProcessAfterInitialization(@NonNull Object bean, @NonNull String beanName) {
                if (bean instanceof RabbitTemplate rabbitTemplate) {
                    rabbitTemplate.setReturnsCallback(returned -> {
                        log.error("触发 return callback");
                        log.debug("exchange: {}", returned.getExchange());
                        log.debug("routingKey: {}", returned.getRoutingKey());
                        log.debug("message: {}", returned.getMessage());
                        log.debug("replyCode: {}", returned.getReplyCode());
                        log.debug("replyText: {}", returned.getReplyText());
                    });
                }
                return bean;
            }
        };
    }
}