package com.hcc.qingfengpu.assetservice.controller;

import com.hcc.qingfengpu.assetservice.domain.dto.DeviceModelDTO;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceModelVO;
import com.hcc.qingfengpu.assetservice.service.AssetModelService;
import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.constant.ModuleConstants;

import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/asset/device-models")
@RequiredArgsConstructor
@RequireModule(ModuleConstants.M02)
public class DeviceModelsController {

    private final AssetModelService assetModelService;

    // 分页查询设备型号
    @GetMapping
    public PageResult<DeviceModelVO> getDeviceModels(@Valid @ModelAttribute PageDTO pageDTO,
                                                     @Valid @ModelAttribute DeviceModelDTO.DeviceModelQueryDTO params) {
        PageResult<DeviceModelVO> deviceModelsVOPage = assetModelService.getDeviceModels(pageDTO, params);
        return deviceModelsVOPage;
    }

    // 新增设备型号
    @PostMapping
    public Result<DeviceModelVO> createDeviceModel(@Valid @RequestBody DeviceModelDTO.DeviceModelCreateDTO params) {
        DeviceModelVO deviceModelVO = assetModelService.createDeviceModel(params);
        return Result.ok(deviceModelVO);
    }

    // 查询设备型号详情
    @GetMapping("/{modelId}")
    public Result<DeviceModelVO.DeviceModelDetailVO> getDeviceModelById(@PathVariable("modelId") Long modelId) {
        DeviceModelVO.DeviceModelDetailVO deviceModelVO = assetModelService.getDeviceModelById(modelId);
        return Result.ok(deviceModelVO);
    }

    // 修改设备型号
    @PutMapping("/{modelId}")
    public Result<Void> updateDeviceModel(@PathVariable("modelId") Long modelId,
                                          @Valid @RequestBody DeviceModelDTO.DeviceModelUpdateDTO params) {
        assetModelService.updateDeviceModel(modelId, params);
        return Result.success();
    }

    // 停用设备型号
    @PostMapping("/{modelId}/disable")
    public Result<Void> disableDeviceModel(@PathVariable("modelId") Long modelId) {
        assetModelService.disableDeviceModel(modelId);
        return Result.success();
    }
}


