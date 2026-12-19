package com.hcc.qingfengpu.assetservice.controller;

import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceVO;
import com.hcc.qingfengpu.assetservice.service.AssetDeviceService;
import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/asset/devices")
@RequiredArgsConstructor
@RequireModule(ModuleConstants.M02)
public class DevicesController {

    private final AssetDeviceService assetDeviceService;

    // 设备分页查询
    @GetMapping
    public PageResult<DeviceVO> getDevices(@Valid @ModelAttribute PageDTO pageDTO, @Valid @ModelAttribute DeviceDTO.DeviceQueryDTO params) {
        PageResult<DeviceVO> deviceVOPageResult = assetDeviceService.getDevices(pageDTO, params);
        return deviceVOPageResult;
    }

    // 新增设备
    @PostMapping
    public Result<DeviceVO> createDevice(@Valid @RequestBody DeviceDTO.DeviceCreateDTO params) {
        DeviceVO deviceVO = assetDeviceService.createDevice(params);
        return Result.ok(deviceVO);
    }

    // 设备详情
    @GetMapping("/{deviceId}")
    public Result<DeviceVO.DeviceDetailVO> getDeviceById(@PathVariable("deviceId") Long deviceId) {
        DeviceVO.DeviceDetailVO deviceVO = assetDeviceService.getDeviceById(deviceId);
        return Result.ok(deviceVO);
    }

    // 修改设备信息
    @PutMapping("/{deviceId}")
    public Result<Void> updateDevice(@PathVariable("deviceId") Long deviceId, @Valid @RequestBody DeviceDTO.DeviceUpdateDTO params) {
        assetDeviceService.updateDevice(deviceId, params);
        return Result.success();
    }

    // 停用设备
    @PostMapping("/{deviceId}/disable")
    public Result<Void> disableDevice(@PathVariable("deviceId") Long deviceId) {
        assetDeviceService.disableDevice(deviceId);
        return Result.success();
    }

    // 设备退役
    @PostMapping("/{deviceId}/retire")
    public Result<Void> retireDevice(@PathVariable("deviceId") Long deviceId, @Valid @RequestBody DeviceDTO.DeviceRetireDTO params) {
        assetDeviceService.retireDevice(deviceId, params);
        return Result.success();
    }

    // 设备转移电站
    @PostMapping("/{deviceId}/transfer")
    public Result<Void> transferDevice(@PathVariable("deviceId") Long deviceId, @Valid @RequestBody DeviceDTO.DeviceTransferDTO params) {
        assetDeviceService.transferDevice(deviceId, params);
        return Result.success();
    }



    // 查询设备归属历史
    @GetMapping("/{deviceId}/history")
    public Result<List<DeviceVO.DeviceHistoryVO>> getDeviceHistory(@PathVariable("deviceId") Long deviceId) {
        List<DeviceVO.DeviceHistoryVO> history = assetDeviceService.getDeviceHistory(deviceId);
        return Result.ok(history);
    }

    // 查询设备关联信息
    @GetMapping("/{deviceId}/relations")
    public Result<DeviceVO.DeviceRelationsVO> getDeviceRelations(@PathVariable("deviceId") Long deviceId) {
        DeviceVO.DeviceRelationsVO relations = assetDeviceService.getDeviceRelations(deviceId);
        return Result.ok(relations);
    }

}