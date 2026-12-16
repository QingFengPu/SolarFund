package com.hcc.qingfengpu.auditclient.mapper;

import com.hcc.qingfengpu.auditclient.entity.AuditOutbox;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
* @author hcc64
* @description 针对表【audit_outbox(待投递审计事件表)】的数据库操作Mapper
* @createDate 2026-12-15 19:38:34
* @Entity com.hcc.qingfengpu.auditclient.AuditOutbox
*/
public interface AuditOutboxMapper extends BaseMapper<AuditOutbox> {
    List<AuditOutbox> selectReadyOutbox(@Param("limit") int limit);

    int retryOutbox(
            @Param("outboxId") Long outboxId,
            @Param("leaseToken") byte[] leaseToken,
            @Param("nextAttemptAt") LocalDateTime nextAttemptAt
    );
}




