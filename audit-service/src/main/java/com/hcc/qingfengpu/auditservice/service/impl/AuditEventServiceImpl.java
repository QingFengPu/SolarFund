package com.hcc.qingfengpu.auditservice.service.impl;

import com.alibaba.nacos.common.utils.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import com.hcc.qingfengpu.auditclient.config.AuditClientConfig;
import com.hcc.qingfengpu.auditclient.dto.AuditEventMessage;
import com.hcc.qingfengpu.auditclient.dto.AuditObjectMessage;
import com.hcc.qingfengpu.auditclient.dto.AuditPersistedAck;
import com.hcc.qingfengpu.auditservice.domain.dto.AuditEventQueryDTO;
import com.hcc.qingfengpu.auditservice.domain.dto.AuditObjectQueryDTO;
import com.hcc.qingfengpu.auditservice.domain.entity.AuditEvent;
import com.hcc.qingfengpu.auditservice.domain.entity.AuditObject;
import com.hcc.qingfengpu.auditservice.domain.vo.AuditDetailVO;
import com.hcc.qingfengpu.auditservice.domain.vo.AuditObjectDetailVO;
import com.hcc.qingfengpu.auditservice.domain.vo.AuditVO;
import com.hcc.qingfengpu.auditservice.service.AuditEventService;
import com.hcc.qingfengpu.auditservice.mapper.AuditEventMapper;
import com.hcc.qingfengpu.auditservice.service.AuditObjectService;
import com.hcc.qingfengpu.auditservice.utils.SummaryBuilder;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.Result;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;

/**
* @author hcc64
* @description 针对表【audit_event(操作审计事件表)】的数据库操作Service实现
* @createDate 2026-12-15 19:10:54
*/
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditEventServiceImpl extends ServiceImpl<AuditEventMapper, AuditEvent>
    implements AuditEventService{

    private final AuditObjectService auditObjectService;

    private final AuditEventMapper auditEventMapper;

    private final RabbitTemplate rabbitTemplate;

    private final SummaryBuilder summaryBuilder;

    @Override
    public PageResult<AuditVO> getAudit(AuditEventQueryDTO params,PageDTO pageDTO) {
        int pageNum = pageDTO.getPage() == null || pageDTO.getPage() < 1 ? 1 : pageDTO.getPage();
        int pageSize = pageDTO.getSize() == null || pageDTO.getSize() < 1 ? 10 : pageDTO.getSize();

        Page<AuditEvent> page = new Page<>(pageNum, pageSize);

        Long accountId = params.getAccountId();
        String sourceDomain = params.getSourceDomain();
        String action = params.getAction();
        String displayName  = params.getDisplayName();
        String actorKind = params.getActorKind();
        String result = params.getResult();
        String moduleCode = params.getModuleCode();
        String traceId = params.getTraceId();
        LocalDateTime occurredAtEnd = params.getOccurredAtEnd();
        LocalDateTime occurredAtStart = params.getOccurredAtStart();

        if (occurredAtStart != null && occurredAtEnd != null && occurredAtStart.isAfter(occurredAtEnd)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED,"开始时间不能晚于结束时间");
        }

        LambdaQueryWrapper<AuditEvent> wrapper = new LambdaQueryWrapper<>();

        wrapper
                .eq(accountId != null, AuditEvent::getAccountId, accountId)
                .like(StringUtils.hasText(displayName), AuditEvent::getDisplayName, displayName )
                .like(StringUtils.hasText(sourceDomain), AuditEvent::getSourceDomain, sourceDomain)
                .eq(StringUtils.hasText(action), AuditEvent::getAction, action)
                .eq(StringUtils.hasText(actorKind), AuditEvent::getActorKind, actorKind)
                .eq(StringUtils.hasText(result), AuditEvent::getResult, result)
                .eq(StringUtils.hasText(moduleCode), AuditEvent::getModuleCode, moduleCode)
                .like(StringUtils.hasText(traceId), AuditEvent::getTraceId, traceId)
                .ge(occurredAtStart != null, AuditEvent::getOccurredAt, occurredAtStart)
                .le(occurredAtEnd != null, AuditEvent::getOccurredAt, occurredAtEnd)
                .orderByDesc(AuditEvent::getOccurredAt);
        IPage<AuditEvent> pageResult = auditEventMapper.selectPage(page, wrapper);

        List<AuditVO> auditVOS = BeanConvertor.convertList(pageResult.getRecords(), AuditVO::new);

        auditVOS.forEach(auditVO -> auditVO.setSummary(summaryBuilder.getSummary(auditVO)));

        return PageResult.success(auditVOS, pageNum, pageSize, pageResult.getTotal());
    }

    @Override
    public AuditDetailVO getDetailAudit(Long eventId) {
        AuditEvent event = auditEventMapper.selectById(eventId);

        if (event == null) {
            throw new ServiceException(ResultEnum.RADE_DATABASE_ERROR, "审计事件不存在");
        }

        AuditDetailVO detail = BeanConvertor.convert(event, AuditDetailVO::new);
        detail.setSummary(summaryBuilder.getSummary(BeanConvertor.convert(event, AuditVO::new)));
        detail.setSourceEventKey(event.getSourceEventKey() == null
                ? null : HexFormat.of().formatHex(event.getSourceEventKey()));

        JsonMapper jsonMapper = JsonMapper.builder().build();
        Object beforeSummary = event.getBeforeSummary();
        Object afterSummary = event.getAfterSummary();
        detail.setBeforeSummary(beforeSummary == null ? null
                : beforeSummary instanceof String text ? text : jsonMapper.writeValueAsString(beforeSummary));
        detail.setAfterSummary(afterSummary == null ? null
                : afterSummary instanceof String text ? text : jsonMapper.writeValueAsString(afterSummary));

        detail.setObjects(auditObjectService.lambdaQuery()
                .eq(AuditObject::getEventId, eventId)
                .orderByAsc(AuditObject::getObjectRefId)
                .list().stream()
                .map(object -> BeanConvertor.convert(object, AuditObjectDetailVO::new))
                .toList());
        return detail;
    }

    @Override
    public PageResult<AuditVO> getAuditByObject(AuditObjectQueryDTO params,PageDTO pageDTO) {
        int pageNum = pageDTO.getPage() == null || pageDTO.getPage() < 1 ? 1 : pageDTO.getPage();
        int pageSize = pageDTO.getSize() == null || pageDTO.getSize() < 1 ? 10 : pageDTO.getSize();

        if (!StringUtils.hasText(params.getObjectType()) || !StringUtils.hasText(params.getObjectId())) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "对象类型和对象 ID 不能为空");
        }
        LocalDateTime start = params.getOccurredAtStart();
        LocalDateTime end = params.getOccurredAtEnd();
        if (start != null && end != null && start.isAfter(end)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "开始时间不能晚于结束时间");
        }

        IPage<AuditEvent> page = auditEventMapper.selectByObject(
                new Page<>(pageNum, pageSize),
                params.getObjectType(),
                params.getObjectId(),
                params.getResult(),
                params.getAction(),
                start,
                end
        );
        List<AuditVO> records = BeanConvertor.convertList(
                page.getRecords(),
                AuditVO::new
        );
        records.forEach(audit -> audit.setSummary(summaryBuilder.getSummary(audit)));

        return PageResult.success(records, pageNum, pageSize, page.getTotal());
    }

    @Override
    @Transactional
    public void saveEvent(AuditEventMessage message) {
// 1. 保存审计事件
        AuditEvent auditEvent = new AuditEvent();
        BeanUtils.copyProperties(message, auditEvent, "sourceEventKey");
        auditEvent.setSourceEventKey(HexFormat.of().parseHex(message.getSourceEventKey()));
//       暂时
        auditEvent.setTraceId("123abc");

        boolean inserted = insertEvent(auditEvent);

        AuditVO auditVO = BeanConvertor.convert(auditEvent, AuditVO::new);

        // 2. 保存审计对象
        List<AuditObjectMessage> objects = message.getObjects();
        if (inserted && objects != null && !objects.isEmpty()) {
            List<AuditObject> auditObjectList = objects.stream()
                    .map(object -> {
                        AuditObject eventObject = BeanConvertor.convert(object, AuditObject::new);
                        eventObject.setEventId(auditEvent.getEventId());
                        return eventObject;
                    })
                    .toList();
            if (!auditObjectService.saveBatch(auditObjectList)){
                throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            }
        }
// 数据库事务提交成功后发送 ACK
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        AuditPersistedAck ack = new AuditPersistedAck();
                        ack.setOutboxId(message.getOutboxId());
                        ack.setSourceEventKey(message.getSourceEventKey());
                        ack.setLeaseToken(message.getLeaseToken());
                        rabbitTemplate.convertAndSend(
                                AuditClientConfig.ACK_EXCHANGE_NAME,
                                AuditClientConfig.ACK_AUDIT_TOPIC + message.getSourceDomain(),
                                ack
                        );
//                        终端日志
                        log.info(summaryBuilder.getSummary(auditVO));
                    }
                }
        );


    }

    //    校验是否重复
    private boolean insertEvent(AuditEvent auditEvent) {
        try {
            // 在当前事务中尝试插入，由唯一索引判断是否重复
            if (this.baseMapper.insert(auditEvent) == 0) {
                throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            }
            return true;
        } catch (DuplicateKeyException e) {
            // 当前读确认同一事件已入库，兼容并发投递和重复投递
            LambdaQueryWrapper<AuditEvent> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.select(AuditEvent::getEventId)
                    .eq(AuditEvent::getSourceDomain, auditEvent.getSourceDomain())
                    .eq(AuditEvent::getSourceEventKey, auditEvent.getSourceEventKey())
                    .last("FOR SHARE");
            if (this.baseMapper.selectOne(queryWrapper) == null) {
                throw e;
            }
            return false;
        }
    }

}




