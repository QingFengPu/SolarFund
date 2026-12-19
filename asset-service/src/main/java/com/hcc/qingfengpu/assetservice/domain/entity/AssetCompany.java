package com.hcc.qingfengpu.assetservice.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;


/**
* 公司
* @TableName asset_company
*/
@Data
@TableName("asset_company")
public class AssetCompany implements Serializable {
    /**
    * 公司编号
    */
    @TableId(type = IdType.AUTO)
    private Long companyId;
    /**
    * 公司业务编码
    */
    private String companyCode;
    /**
    * 企业名称
    */
    private String name;
    /**
    * ACTIVE/DISABLED
    */
    private String status;

}
