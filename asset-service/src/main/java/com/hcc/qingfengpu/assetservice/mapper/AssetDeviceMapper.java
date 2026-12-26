package com.hcc.qingfengpu.assetservice.mapper;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice;
import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 * @Entity com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice
 */
public interface AssetDeviceMapper extends BaseMapper<AssetDevice> {

    Page<AssetDevice> selectPageByQuery(Page<AssetDevice> page,
                                        @Param("query") DeviceDTO.DeviceQueryDTO query,
                                        @Param("validAt") LocalDateTime validAt);

    AssetDevice selectByIdForUpdate(@Param("deviceId") Long deviceId);

    /**
     * 查询指定电站的有效设备
     */
    List<AssetDevice> selectByStation(@Param("stationId") Long stationId, @Param("validAt") LocalDateTime validAt);

    /**
     * 查询指定地区内电站的有效设备
     */
    List<AssetDevice> selectByRegion(@Param("regionId") Long regionId, @Param("validAt") LocalDateTime validAt);

    /**
     * 查询指定型号的设备
     */
    List<AssetDevice> selectByType(@Param("deviceType") String deviceType);

    /**
     * 查询设备总数量（支持电站/地区/型号过滤）
     */
    Long selectCountByQuery(@Param("wrapper") QueryWrapper<AssetDevice> wrapper);

    /**
     * 查询设备列表（支持电站/地区/型号过滤）
     */
    List<AssetDevice> selectListByQuery(@Param("wrapper") QueryWrapper<AssetDevice> wrapper);
}
