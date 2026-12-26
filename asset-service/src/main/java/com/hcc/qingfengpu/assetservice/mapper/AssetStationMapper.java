package com.hcc.qingfengpu.assetservice.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetStation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
* @author hcc64
* @createDate 2026-12-19 17:09:35
* @Entity com.hcc.qingfengpu.assetservice.domain.entity.AssetStation
*/
@Mapper
public interface AssetStationMapper extends BaseMapper<AssetStation> {

    /**
     * 获取电站设备列表（按时间段过滤）
     * @param stationId 电站ID
     * @param now 当前时间
     * @return 设备ID列表
     */
    Page<AssetDevice> selectStationDevices(
            Page<AssetDevice> page,
            @Param("stationId") Long stationId,
            @Param("now") LocalDateTime now,
            @Param("lifecycleStatus") String lifecycleStatus,
            @Param("deviceType") String deviceType);

}
