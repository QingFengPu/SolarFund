package com.hcc.qingfengpu.assetservice.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;


/**
* 设备归属期
* @TableName asset_device_site
*/
@Data
@TableName("asset_device_site")
public class AssetDeviceSite implements Serializable {

    /**
    * 设备归属期编号
    */
    @TableId(type = IdType.AUTO)
    private Long placementId;
    /**
    * 设备编号
    */
    private Long deviceId;
    /**
    * 所属电站编号
    */
    private Long stationId;
    /**
    * 归属开始时刻
    */
    private LocalDateTime validFrom;
    /**
    * 归属结束时刻
    */
    private LocalDateTime validTo;

}
