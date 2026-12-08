package com.hcc.qingfengpu.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcc.qingfengpu.common.exception.UnauthorizedException;
import com.hcc.qingfengpu.common.result.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.core5.http.HttpStatus;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;
/*
* 此异常处理器为gateway专属,用于处理WebFlux的异常
* */

@Slf4j
@Component
@Order(-2)
@RequiredArgsConstructor
public class GatewayExceptionHandler implements WebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        int status = HttpStatus.SC_INTERNAL_SERVER_ERROR;
        String message = "系统内部错误";
        if (ex instanceof UnauthorizedException) {
            status = HttpStatus.SC_UNAUTHORIZED;
            message = ex.getMessage();
        }
        log.error("Gateway请求异常: {}", ex.getMessage());

        exchange.getResponse().setStatusCode(HttpStatusCode.valueOf(status));
        exchange.getResponse().getHeaders()
                .setContentType(MediaType.APPLICATION_JSON);
        // 这里替换成你项目中 Result 的实际构造方式
        Result<Void> result = Result.fail(message);
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(result);
            DataBuffer buffer = exchange.getResponse()
                    .bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            return Mono.error(e);
        }
    }
}