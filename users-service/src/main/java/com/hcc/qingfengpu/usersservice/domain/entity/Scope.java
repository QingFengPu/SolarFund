package com.hcc.qingfengpu.usersservice.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
* 模块范围授权表
* @TableName iam_scope
*/
@TableName(value ="iam_scope")
@Data
public class Scope implements Serializable {

    /**
    * 授权记录编号，主键
    */
    @TableId(type = IdType.AUTO)
    private Long id;
    /**
    * 账号角色任期编号
    */
    private Long assignmentId;
    /**
    * 角色编号，用于校验任期与模块许可
    */
    private String roleCode;
    /**
    * 范围授权适用的模块编号
    */
    private String moduleCode;
    /**
    * 可访问对象层级
    */
    private String scopeType;
    /**
    * 公司/地区/电站编号，平台级或公共范围为空
    */
    private Long scopeId;
    /**
    * 范围授权生效时刻
    */
    private LocalDateTime validFrom;
    /**
    * 范围授权撤销或到期时刻，空表示未截止
    */
    private LocalDateTime validTo;
}
