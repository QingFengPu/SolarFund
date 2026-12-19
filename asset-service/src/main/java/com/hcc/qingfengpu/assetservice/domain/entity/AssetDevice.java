package com.hcc.qingfengpu.assetservice.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

/**
* 设备
* @TableName asset_device
*/
@Data
@TableName(value = "asset_device", autoResultMap = true)
public class AssetDevice implements Serializable {

    /**
    * 设备编号
    */
    @TableId(type = IdType.AUTO)
    private Long deviceId;
    /**
    * 全平台设备资产编码
    */
    private String deviceCode;
    /**
    * 设备型号编号
    */
    private Long deviceModelId;
    /**
    * 设备名称
    */
    private String name;
    /**
    * 设备个体参数
    */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object parameters;
    /**
    * PENDING/ACTIVE/DISABLED/RETIRED
    */
    @TableField("lifecycle_status")
    private String lifecycleStatus;
    /**
    * 设备投运时刻
    */
    private LocalDateTime commissionedAt;
    /**
    * 设备退役时刻
    */
    private LocalDateTime retiredAt;


}
