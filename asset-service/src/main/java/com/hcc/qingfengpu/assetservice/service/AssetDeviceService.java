package com.hcc.qingfengpu.assetservice.service;

import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceVO;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import jakarta.validation.Valid;

import java.util.List;

/**
* @author hcc64
* @createDate 2026-12-19 17:09:35
*/
public interface AssetDeviceService extends IService<AssetDevice> {

    DeviceVO.DeviceRelationsVO getDeviceRelations(Long deviceId);

    List<DeviceVO.DeviceHistoryVO> getDeviceHistory(Long deviceId);

    void transferDevice(Long deviceId, DeviceDTO.@Valid DeviceTransferDTO params);

    void retireDevice(Long deviceId, DeviceDTO.@Valid DeviceRetireDTO params);

    void disableDevice(Long deviceId);

    void updateDevice(Long deviceId, DeviceDTO.@Valid DeviceUpdateDTO params);

    DeviceVO.DeviceDetailVO getDeviceById(Long deviceId);

    DeviceVO createDevice(DeviceDTO.@Valid DeviceCreateDTO params);

    PageResult<DeviceVO> getDevices(@Valid PageDTO pageDTO, DeviceDTO.@Valid DeviceQueryDTO params);
}
