package com.hcc.qingfengpu.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigInteger;

//将项目中的Long-BigInteger输出到前端自动转换为字符串
@Configuration
@ConditionalOnClass(SimpleModule.class)
public class JsonConfig {

    @Bean
    public JsonMapperBuilderCustomizer jacksonObjectMapperBuilderCustomizer() {
        return builder -> {
            SimpleModule module = new SimpleModule();

            module.addSerializer(Long.class, ToStringSerializer.instance);
            module.addSerializer(Long.TYPE, ToStringSerializer.instance);
            module.addSerializer(BigInteger.class, ToStringSerializer.instance);

            builder.addModule(module);
        };
    }
}