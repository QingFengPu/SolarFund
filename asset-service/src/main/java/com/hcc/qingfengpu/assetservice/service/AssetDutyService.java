package com.hcc.qingfengpu.assetservice.service;

import com.hcc.qingfengpu.assetservice.domain.dto.DutyDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDuty;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.assetservice.domain.vo.DutyVO;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import jakarta.validation.Valid;

/**
* @author hcc64
* @createDate 2026-12-19 17:09:35
*/
public interface AssetDutyService extends IService<AssetDuty> {

    PageResult<DutyVO> getDuties(PageDTO pageDTO, DutyDTO.DutyQueryDTO params);

    DutyVO assignDuty(DutyDTO.DutyAssignDTO params);

    void endDuty(Long assignmentId, DutyDTO.DutyEndDTO params);
}
