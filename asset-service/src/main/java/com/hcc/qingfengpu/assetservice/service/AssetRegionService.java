package com.hcc.qingfengpu.assetservice.service;

import com.hcc.qingfengpu.assetservice.domain.dto.RegionDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetRegion;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.assetservice.domain.vo.RegionVO;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import jakarta.validation.Valid;

/**
* @author hcc64
* @createDate 2026-12-19 17:09:35
*/
public interface AssetRegionService extends IService<AssetRegion> {

    PageResult<RegionVO> getRegions(RegionDTO.RegionQueryDTO params, PageDTO page , Long companyId);

    RegionVO createRegion(RegionDTO.RegionCreateDTO params , Long companyId);

    RegionVO.RegionDetailVO getRegionById(Long regionId);

    void updateRegion(Long regionId, RegionDTO.RegionUpdateDTO params);

    void disableRegion(Long regionId);
}
