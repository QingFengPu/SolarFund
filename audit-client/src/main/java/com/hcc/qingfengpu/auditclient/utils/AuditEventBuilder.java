package com.hcc.qingfengpu.auditclient.utils;

import com.hcc.qingfengpu.common.constant.audit.AuditActorKind;
import com.hcc.qingfengpu.auditclient.dto.AuditEventMessage;
import com.hcc.qingfengpu.auditclient.dto.AuditObjectMessage;
import org.slf4j.MDC;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

public class AuditEventBuilder {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuditEventMessage message = new AuditEventMessage();

    private AuditEventBuilder(String sourceDomain, Long accountId,
                              String moduleCode, String action
    ,String displayName) {

        message.setSourceDomain(sourceDomain);
        message.setSourceEventKey(generateEventKey());
        message.setTraceId(MDC.get("traceId"));
        message.setActorKind(accountId == null ? AuditActorKind.SYSTEM : AuditActorKind.ACCOUNT);
        message.setAccountId(accountId);
        message.setDisplayName(displayName);
        message.setModuleCode(moduleCode);
        message.setAction(action);
        message.setOccurredAt(LocalDateTime.now(ZoneOffset.UTC));
    }

    public static AuditEventBuilder create(
            String sourceDomain, Long accountId,
            String moduleCode, String action, String displayName) {
        return new AuditEventBuilder(sourceDomain, accountId, moduleCode, action,displayName);
    }

    public AuditEventBuilder result(String result) {
        message.setResult(result);
        return this;
    }

    public AuditEventBuilder account(Long accountId) {
        message.setAccountId(accountId);
        message.setActorKind(accountId == null ? AuditActorKind.SYSTEM : AuditActorKind.ACCOUNT);
        return this;
    }

    public AuditEventBuilder displayName(String displayName) {
        message.setDisplayName(displayName);
        return this;
    }

    public AuditEventBuilder reason(String reasonCode) {
        message.setReason(reasonCode);
        return this;
    }

    public AuditEventBuilder before(Map<String, Object> beforeSummary) {
        message.setBeforeSummary(beforeSummary);
        return this;
    }

    public AuditEventBuilder after(Map<String, Object> afterSummary) {
        message.setAfterSummary(afterSummary);
        return this;
    }

    public AuditEventBuilder objects(List<AuditObjectMessage> objects) {
        message.setObjects(objects);
        return this;
    }

    public AuditEventBuilder object(AuditObjectMessage object) {
        List<AuditObjectMessage> objects = new ArrayList<>(message.getObjects());
        objects.add(object);
        message.setObjects(objects);
        return this;
    }

    public AuditEventMessage build() {
        return message;
    }

    private static String generateEventKey() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
