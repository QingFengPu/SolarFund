package com.hcc.qingfengpu.auditservice.controller;

import com.hcc.qingfengpu.auditservice.domain.dto.AuditEventQueryDTO;
import com.hcc.qingfengpu.auditservice.domain.dto.AuditObjectQueryDTO;
import com.hcc.qingfengpu.auditservice.domain.vo.AuditDetailVO;
import com.hcc.qingfengpu.auditservice.domain.vo.AuditVO;
import com.hcc.qingfengpu.auditservice.service.AuditEventService;
import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditEventService auditEventService;

//    模糊查询审计信息
    @RequireModule(ModuleConstants.M13)
    @GetMapping("/events")
    public PageResult<AuditVO> getAudit(@Valid @ModelAttribute AuditEventQueryDTO params,@Valid @ModelAttribute PageDTO pageDTO ){
        PageResult<AuditVO> auditVOPageResult = auditEventService.getAudit(params,pageDTO);
        return auditVOPageResult;
    }

//    详细查询某个审计信息
    @RequireModule(ModuleConstants.M13)
    @GetMapping("/events/{eventId}")
    public Result<AuditDetailVO> getDetailAudit(@PathVariable Long eventId){
        AuditDetailVO auditDetailVO = auditEventService.getDetailAudit(eventId);
        return Result.ok(auditDetailVO);
    }

//    查询关于某个对象的审计信息
    @RequireModule(ModuleConstants.M13)
    @GetMapping("/objects/events")
    public PageResult<AuditVO> getAuditByObject(@Valid @ModelAttribute AuditObjectQueryDTO params,@Valid @ModelAttribute PageDTO pageDTO ){
        PageResult<AuditVO> auditVOPageResult = auditEventService.getAuditByObject(params,pageDTO);
        return auditVOPageResult;
    }
}
