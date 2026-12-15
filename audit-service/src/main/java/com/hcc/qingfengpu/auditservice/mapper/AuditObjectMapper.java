package com.hcc.qingfengpu.auditservice.mapper;

import com.hcc.qingfengpu.auditservice.domain.entity.AuditObject;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
* @author hcc64
* @description 针对表【audit_object(审计对象引用表)】的数据库操作Mapper
* @createDate 2026-12-15 19:10:54
* @Entity com.hcc.qingfengpu.auditservice.AuditObject
*/
@Mapper
public interface AuditObjectMapper extends BaseMapper<AuditObject> {

}




