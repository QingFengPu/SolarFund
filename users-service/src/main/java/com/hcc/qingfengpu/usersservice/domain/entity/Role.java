package com.hcc.qingfengpu.usersservice.domain.entity;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
* 预设角色表
* @TableName iam_role
*/
@TableName(value ="iam_role")
@Data
public class Role implements Serializable {

    /**
    * 角色编码，权限判断用，唯一
    */
    @TableId
    private String roleCode;
    /**
    * 角色显示名称
    */
    private String roleName;

}
