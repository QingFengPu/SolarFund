package com.hcc.qingfengpu.assetservice.controller;

import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.hcc.qingfengpu.assetservice.domain.dto.DutyDTO;
import com.hcc.qingfengpu.assetservice.domain.dto.StationDTO;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceVO;
import com.hcc.qingfengpu.assetservice.domain.vo.DutyVO;
import com.hcc.qingfengpu.assetservice.domain.vo.StationVO;
import com.hcc.qingfengpu.assetservice.service.AssetStationService;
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
@RequestMapping("/asset/stations")
@RequiredArgsConstructor
@RequireModule(ModuleConstants.M02)
public class StationsController {
    private final AssetStationService assetstationService;

    // 分页查询电站
    @GetMapping
    public PageResult<StationVO> getStations(@Valid @ModelAttribute PageDTO pageDTO, @Valid @ModelAttribute StationDTO.StationQueryDTO params) {
        PageResult<StationVO> stationVOPage = assetstationService.getStations(pageDTO, params);
        return stationVOPage;
    }

    // 新增电站
    @PostMapping
    public Result<StationVO> createStation(@Valid @RequestBody StationDTO.StationCreateDTO params) {
        StationVO stationVO = assetstationService.createStation(params);
        return Result.ok(stationVO);
    }

    // 查询电站详情
    @GetMapping("/{stationId}")
    public Result<StationVO.StationDetailVO> getStationById(@PathVariable("stationId") Long stationId) {
        StationVO.StationDetailVO stationVO = assetstationService.getStationById(stationId);
        return Result.ok(stationVO);
    }

    // 修改电站基础信息
    @PutMapping("/{stationId}")
    public Result<Void> updateStation(@PathVariable("stationId") Long stationId, @Valid @RequestBody StationDTO.StationUpdateDTO params) {
        assetstationService.updateStation(stationId, params);
        return Result.success();
    }

    // 停用电站
    @DeleteMapping("/{stationId}")
    public Result<Void> disableStation(@PathVariable("stationId") Long stationId) {
        assetstationService.disableStation(stationId);
        return Result.success();
    }

    // 分页查询电站设备
    @GetMapping("/{stationId}/devices")
    public PageResult<DeviceVO> getStationDevices(@PathVariable("stationId") Long stationId, @Valid @ModelAttribute PageDTO pageDTO, @Valid @ModelAttribute DeviceDTO.StationDeviceQueryDTO params) {
        PageResult<DeviceVO> DeviceVOPage = assetstationService.getStationDevices(stationId, pageDTO, params);
        return DeviceVOPage;
    }

    // 查询电站负责人
    @GetMapping("/{stationId}/responsibles")
    public Result<List<DutyVO.ResponsibleVO>> getStationResponsibles(@PathVariable("stationId") Long stationId, @Valid @ModelAttribute DutyDTO.ResponsibleQueryDTO params) {
        List<DutyVO.ResponsibleVO> responsibles = assetstationService.getStationResponsibles(stationId, params);
        return Result.ok(responsibles);
    }
}

