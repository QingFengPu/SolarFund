package com.hcc.qingfengpu.assetservice.service;

import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.hcc.qingfengpu.assetservice.domain.dto.DutyDTO;
import com.hcc.qingfengpu.assetservice.domain.dto.StationDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetStation;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceVO;
import com.hcc.qingfengpu.assetservice.domain.vo.DutyVO;
import com.hcc.qingfengpu.assetservice.domain.vo.StationVO;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import jakarta.validation.Valid;

import java.util.List;

/**
* @author hcc64
* @createDate 2026-12-19 17:09:35
*/
public interface AssetStationService extends IService<AssetStation> {

    PageResult<StationVO> getStations(PageDTO pageDTO, StationDTO.StationQueryDTO params);

    StationVO createStation(StationDTO.StationCreateDTO params);

    StationVO.StationDetailVO getStationById(Long stationId);

    void updateStation(Long stationId, StationDTO.StationUpdateDTO params);

    void disableStation(Long stationId);

    PageResult<DeviceVO> getStationDevices(Long stationId,PageDTO pageDTO, DeviceDTO.StationDeviceQueryDTO params);

    List<DutyVO.ResponsibleVO> getStationResponsibles(Long stationId, DutyDTO.ResponsibleQueryDTO params);
}
