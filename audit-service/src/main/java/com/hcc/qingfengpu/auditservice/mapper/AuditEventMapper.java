package com.hcc.qingfengpu.auditservice.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hcc.qingfengpu.auditservice.domain.entity.AuditEvent;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
* @author hcc64
* @description 针对表【audit_event(操作审计事件表)】的数据库操作Mapper
* @createDate 2026-12-15 19:10:54
* @Entity com.hcc.qingfengpu.auditservice.AuditEvent
*/
@Mapper
public interface AuditEventMapper extends BaseMapper<AuditEvent> {
    IPage<AuditEvent> selectByObject(
            Page<AuditEvent> page,
            @Param("objectType") String objectType,
            @Param("objectId") String objectId,
            @Param("result") String result,
            @Param("action") String action,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );
}




