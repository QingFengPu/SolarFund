package com.hcc.qingfengpu.assetservice.mapper;

import com.hcc.qingfengpu.assetservice.domain.entity.AssetDeviceSite;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
* @author hcc64
* @createDate 2026-12-19 17:09:35
* @Entity com.hcc.qingfengpu.assetservice.domain.entity.AssetDeviceSite
*/
public interface AssetDeviceSiteMapper extends BaseMapper<AssetDeviceSite> {

    AssetDeviceSite selectFuturePlacement(@Param("deviceId") Long deviceId,
                                          @Param("effectiveAt") LocalDateTime effectiveAt);

    AssetDeviceSite selectCurrentPlacement(@Param("deviceId") Long deviceId,
                                           @Param("at") LocalDateTime at);

}
