package com.hcc.qingfengpu.auditclient.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.auditclient.config.AuditClientConfig;
import com.hcc.qingfengpu.auditclient.dto.AuditPersistedAck;
import com.hcc.qingfengpu.common.exception.AuditAckException;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.ResultEnum;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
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
import java.util.HexFormat;
import java.util.List;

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

    private final JsonMapper jsonMapper;

    private final AuditOutboxMapper auditOutboxMapper;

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
    public void saveToOutbox(AuditEventMessage message) {

        // 生成32字节随机事件键
        byte[] eventKey = new byte[32];
        RANDOM.nextBytes(eventKey);
//     转为字符串方便rabbitmq传输
        String eventKeyHex = HexFormat.of().formatHex(eventKey);
        message.setSourceEventKey(eventKeyHex);

        // 将完整审计事件转换为JSON
        String payload;
        try {
            payload = jsonMapper.writeValueAsString(message);
        } catch (JacksonException e) {
            throw new RuntimeException("审计事件序列化失败", e);
        }

        // 创建Outbox记录
        LocalDateTime now = LocalDateTime.now();

        AuditOutbox outbox = new AuditOutbox();
        outbox.setSourceEventKey(eventKey);
        outbox.setPayload(payload);
        outbox.setCreatedAt(now);
        outbox.setNextAttemptAt(now);
        outbox.setAttemptCount(0);

        // 保存数据库
        this.save(outbox);
    }

    @Transactional
    @Override
    public List<AuditOutbox> getReadyOutbox(int limit) {
        // 1. 查询并锁定待投递记录
        List<AuditOutbox> list = auditOutboxMapper.selectReadyOutbox(limit);
        if (list.isEmpty()) {
            return list;
        }
        // 2. 设置租约有效期
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime leaseUntil = now.plusSeconds(AuditClientConfig.DEFAULT_LEASE_UNTIL);
        // 3. 更新每条记录的租约
        for (AuditOutbox outbox : list) {
            // 生成新的租约令牌
            byte[] leaseToken = new byte[16];
            RANDOM.nextBytes(leaseToken);
            outbox.setLeaseToken(leaseToken);
//            过期时间
            outbox.setLeaseUntil(leaseUntil);
            // 投递次数加一
            outbox.setAttemptCount(outbox.getAttemptCount() + 1);
            // 更新数据库
            auditOutboxMapper.updateById(outbox);
        }
        // 4. 返回领取到的记录
        return list;
    }

    public void retryOutbox(Long outboxId, byte[] leaseToken, int attemptCount) {
//      最大重试次数
        if (attemptCount >= AuditClientConfig.MAX_RESEND) {
            LambdaUpdateWrapper<AuditOutbox> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(AuditOutbox::getOutboxId, outboxId).isNull(AuditOutbox::getSentAt)
                    .set(AuditOutbox::getSentAt, LocalDateTime.now())
                    .set(AuditOutbox::getLeaseToken, null)
                    .set(AuditOutbox::getLeaseUntil, null);
            auditOutboxMapper.update(updateWrapper);
        }

        // 计算下一次重试时间
        int delaySeconds = Math.min(5 * (1 << Math.min(attemptCount - 1, 6)), 300);
        LocalDateTime nextAttemptAt = LocalDateTime.now().plusSeconds(delaySeconds);
        auditOutboxMapper.retryOutbox(outboxId, leaseToken, nextAttemptAt);
    }

    @Override
    @Transactional
    public void handlePersistedAck(AuditPersistedAck ack) {
        // 1. 根据 Outbox ID 查询记录
        AuditOutbox outbox = this.getById(ack.getOutboxId());
        if (outbox == null) {
            throw new AuditAckException(ResultEnum.AUDIT_SEND_ERROR);
        }
        // 2. 校验 sourceEventKey
        String sourceEventKey = HexFormat.of().formatHex(outbox.getSourceEventKey());

        if (!sourceEventKey.equals(ack.getSourceEventKey())) {
            throw new AuditAckException(ResultEnum.AUDIT_SEND_ERROR);
        }

        // 3. 重复 ACK 直接返回，保留首次确认时间
        if (outbox.getSentAt() != null) {
            return;
        }
        // 4. 入库确认只关联事件身份，允许旧租约的 ACK 完成本次事件
        LambdaUpdateWrapper<AuditOutbox> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AuditOutbox::getOutboxId, ack.getOutboxId())
                .eq(AuditOutbox::getSourceEventKey, outbox.getSourceEventKey())
                .isNull(AuditOutbox::getSentAt)
                .set(AuditOutbox::getSentAt, LocalDateTime.now())
                .set(AuditOutbox::getLeaseToken, null)
                .set(AuditOutbox::getLeaseUntil, null);
        auditOutboxMapper.update(updateWrapper);
    }
}



