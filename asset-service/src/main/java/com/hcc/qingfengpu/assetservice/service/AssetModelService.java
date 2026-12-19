package com.hcc.qingfengpu.assetservice.service;

import com.hcc.qingfengpu.assetservice.domain.dto.DeviceModelDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetModel;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceModelVO;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import jakarta.validation.Valid;

/**
* @author hcc64
* @createDate 2026-12-19 17:09:35
*/
public interface AssetModelService extends IService<AssetModel> {

    PageResult<DeviceModelVO> getDeviceModels(PageDTO pageDTO, DeviceModelDTO.DeviceModelQueryDTO params);

    DeviceModelVO createDeviceModel(DeviceModelDTO.DeviceModelCreateDTO params);

    DeviceModelVO.DeviceModelDetailVO getDeviceModelById(Long modelId);

    void updateDeviceModel(Long modelId, DeviceModelDTO.DeviceModelUpdateDTO params);

    void disableDeviceModel(Long modelId);
}
