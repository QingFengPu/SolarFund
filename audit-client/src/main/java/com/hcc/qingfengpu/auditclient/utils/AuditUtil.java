package com.hcc.qingfengpu.auditclient.utils;

import com.hcc.qingfengpu.auditclient.dto.AuditEventMessage;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class AuditUtil {

    private final AuditOutboxService auditOutboxService;

    public AuditEventBuilder initAudit(String sourceDomain, String module, String action) {
        return AuditEventBuilder
                .create(sourceDomain, UserContext.getAccountId(), module, action,UserContext.getDisplayName())
                .before(Map.of())
                .after(Map.of());
    }

    public ServiceException auditFailure(AuditEventBuilder auditBuilder, ServiceException exception) {
        AuditEventMessage message = auditBuilder
                .result(AuditResult.FAILED)
                .reason(exception.getMessage())
                .build();
        try {
            auditOutboxService.saveFailureEvent(message);
        } catch (RuntimeException auditException) {
            exception.addSuppressed(auditException);
        }
        return exception;
    }
}
