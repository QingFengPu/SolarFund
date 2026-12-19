package com.hcc.qingfengpu.assetservice.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.io.Serializable;


/**
* 设备型号
* @TableName asset_model
*/
@Data
@TableName(value = "asset_model", autoResultMap = true)
public class AssetModel implements Serializable {

    /**
    * 设备型号编号
    */
    @TableId(type = IdType.AUTO)
    private Long deviceModelId;
    /**
    * PANEL/CONTROLLER/INVERTER
    */
    private String deviceType;
    /**
    * 制造商，NULL表示未知
    */
    private String manufacturer;
    /**
    * 厂商型号编码
    */
    private String modelCode;
    /**
    * 型号级规格参数
    */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object specification;
    /**
    * ACTIVE/DISABLED
    */
    private String status;


}
