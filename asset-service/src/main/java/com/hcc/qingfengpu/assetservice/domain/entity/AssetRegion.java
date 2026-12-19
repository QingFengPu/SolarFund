package com.hcc.qingfengpu.assetservice.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;


/**
* 地区
* @TableName asset_region
*/
@Data
@TableName("asset_region")
public class AssetRegion implements Serializable {

    /**
    * 地区编号
    */
    @TableId(type = IdType.AUTO)
    private Long regionId;
    /**
    * 所属公司编号
    */
    private Long companyId;
    /**
    * 公司内地区编码
    */
    private String regionCode;
    /**
    * 地区名称
    */
    private String name;
    /**
    * ACTIVE/DISABLED
    */
    private String status;
}
