package com.hcc.qingfengpu.auditservice.service;

import com.hcc.qingfengpu.auditclient.dto.AuditEventMessage;
import com.hcc.qingfengpu.auditservice.domain.dto.AuditEventQueryDTO;
import com.hcc.qingfengpu.auditservice.domain.dto.AuditObjectQueryDTO;
import com.hcc.qingfengpu.auditservice.domain.entity.AuditEvent;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.auditservice.domain.vo.AuditDetailVO;
import com.hcc.qingfengpu.auditservice.domain.vo.AuditVO;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import jakarta.validation.Valid;

/**
* @author hcc64
* @description 针对表【audit_event(操作审计事件表)】的数据库操作Service
* @createDate 2026-12-15 19:10:54
*/
public interface AuditEventService extends IService<AuditEvent> {

    void saveEvent(AuditEventMessage message);

    PageResult<AuditVO> getAudit(AuditEventQueryDTO params,PageDTO pageDTO);

    AuditDetailVO getDetailAudit(Long eventId);

    PageResult<AuditVO> getAuditByObject(AuditObjectQueryDTO params,PageDTO pageDTO);
}
