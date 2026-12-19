package com.hcc.qingfengpu.assetservice.controller;

import com.hcc.qingfengpu.assetservice.domain.dto.DutyDTO;
import com.hcc.qingfengpu.assetservice.domain.vo.DutyVO;
import com.hcc.qingfengpu.assetservice.service.AssetDutyService;
import com.hcc.qingfengpu.assetservice.service.DutyService;
import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/asset/duties")
@RequiredArgsConstructor
@RequireModule(ModuleConstants.M02)
public class DutiesController {

    private final AssetDutyService assetDutyService;

    // 负责人指派分页查询
    @GetMapping
    public PageResult<DutyVO> getDuties(@Valid @ModelAttribute PageDTO pageDTO, @Valid @ModelAttribute DutyDTO.DutyQueryDTO params) {
        return assetDutyService.getDuties(pageDTO, params);
    }

    // 指派负责人
    @PostMapping
    public Result<DutyVO> assignDuty(@Valid @RequestBody DutyDTO.DutyAssignDTO params) {
        DutyVO dutyVO = assetDutyService.assignDuty(params);
        return Result.ok(dutyVO);
    }

    // 结束负责人任期
    @DeleteMapping("/{assignmentId}")
    public Result<Void> endDuty(@PathVariable("assignmentId") Long assignmentId, @Valid @RequestBody DutyDTO.DutyEndDTO params) {
        assetDutyService.endDuty(assignmentId, params);
        return Result.success();
    }

}
