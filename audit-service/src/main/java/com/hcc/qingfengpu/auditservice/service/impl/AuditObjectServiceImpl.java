package com.hcc.qingfengpu.auditservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.auditservice.domain.entity.AuditObject;
import com.hcc.qingfengpu.auditservice.service.AuditObjectService;
import com.hcc.qingfengpu.auditservice.mapper.AuditObjectMapper;
import org.springframework.stereotype.Service;

/**
* @author hcc64
* @description 针对表【audit_object(审计对象引用表)】的数据库操作Service实现
* @createDate 2026-12-15 19:10:54
*/
@Service
public class AuditObjectServiceImpl extends ServiceImpl<AuditObjectMapper, AuditObject>
    implements AuditObjectService{

}




