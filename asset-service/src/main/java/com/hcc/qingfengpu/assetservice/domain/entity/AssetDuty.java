package com.hcc.qingfengpu.assetservice.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;
/**
* 负责人指派
* @TableName asset_duty
*/
@Data
@TableName("asset_duty")
public class AssetDuty implements Serializable {

    /**
    * 负责人指派编号
    */
    @TableId(type = IdType.AUTO)
    private Long assignmentId;
    /**
    * 负责人账号编号
    */

    private Long accountId;
    /**
    * 地区编号
    */
    private Long regionId;
    /**
    * 电站编号
    */
    private Long stationId;
    /**
    * 设备编号
    */
    private Long deviceId;
    /**
    * 职责代码
    */
    private String duty;
    /**
    * 任期开始时刻
    */
    private LocalDateTime validFrom;
    /**
    * 任期结束时刻
    */
    private LocalDateTime validTo;

}
