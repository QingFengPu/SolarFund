package com.hcc.qingfengpu.assetservice.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Date;
/**
* 电站
* @TableName asset_station
*/
@Data
@TableName(value = "asset_station", autoResultMap = true)
public class AssetStation implements Serializable {

    /**
    * 电站编号
    */
    @TableId(type = IdType.AUTO)
    private Long stationId;
    /**
    * 所属地区编号
    */
    private Long regionId;
    /**
    * 全平台电站编码
    */
    private String stationCode;
    /**
    * 电站名称
    */
    private String name;
    /**
    * 位置或详细地址
    */
    private String location;
    /**
    * 经度
    */
    private BigDecimal latitude;
    /**
    * 纬度
    */
    private BigDecimal longitude;
    /**
    * 装机容量
    */
    private BigDecimal installedCapacityKw;
    /**
    * 投运时刻
    */
    private LocalDateTime commissionedAt;
    /**
    * ACTIVE/DISABLED
    */
    @com.baomidou.mybatisplus.annotation.TableField(value = "construction_info", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private Object constructionInfo;
    private String status;
}
