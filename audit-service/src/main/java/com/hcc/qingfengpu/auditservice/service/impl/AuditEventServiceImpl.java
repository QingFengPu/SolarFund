package com.hcc.qingfengpu.auditservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.auditservice.domain.entity.AuditEvent;
import com.hcc.qingfengpu.auditservice.service.AuditEventService;
import com.hcc.qingfengpu.auditservice.mapper.AuditEventMapper;
import org.springframework.stereotype.Service;

/**
* @author hcc64
* @description 针对表【audit_event(操作审计事件表)】的数据库操作Service实现
* @createDate 2026-12-15 19:10:54
*/
@Service
public class AuditEventServiceImpl extends ServiceImpl<AuditEventMapper, AuditEvent>
    implements AuditEventService{

}




