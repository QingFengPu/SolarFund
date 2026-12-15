package com.hcc.qingfengpu.auditclient.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcc.qingfengpu.auditclient.dto.AuditEventMessage;
import com.hcc.qingfengpu.auditclient.entity.AuditOutbox;
import com.hcc.qingfengpu.auditclient.mapper.AuditOutboxMapper;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;

/**
 * @author hcc64
 * @description 针对表【audit_outbox(待投递审计事件表)】的数据库操作Service实现
 * @createDate 2026-12-15 19:38:34
 */

@Service
@RequiredArgsConstructor
public class AuditOutboxServiceImpl
        extends ServiceImpl<AuditOutboxMapper, AuditOutbox>
        implements AuditOutboxService {

    private final ObjectMapper objectMapper;

    private static final SecureRandom RANDOM = new SecureRandom();

    // 正常保存，加入当前业务事务
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveEvent(AuditEventMessage message) {
        saveToOutbox(message);
    }


    // 失败审计，使用独立事务
    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            rollbackFor = Exception.class
    )
    @Override
    public void saveFailureEvent(AuditEventMessage message) {
        saveToOutbox(message);
    }

    // 实际保存逻辑
    private void saveToOutbox(AuditEventMessage message) {

        // 生成32字节随机事件键
        byte[] eventKey = new byte[32];
        RANDOM.nextBytes(eventKey);

        String eventKeyHex = HexFormat.of().formatHex(eventKey);
        message.setSourceEventKey(eventKeyHex);

        // 将完整审计事件转换为JSON
        String payload;
        try {
            payload = objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("审计事件序列化失败", e);
        }

        // 创建Outbox记录
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        AuditOutbox outbox = new AuditOutbox();
        outbox.setSourceEventKey(eventKey);
        outbox.setPayload(payload);
        outbox.setCreatedAt(now);
        outbox.setNextAttemptAt(now);
        outbox.setAttemptCount(0);

        // 保存数据库
        this.save(outbox);
    }
}



