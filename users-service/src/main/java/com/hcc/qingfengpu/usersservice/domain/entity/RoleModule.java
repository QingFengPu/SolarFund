package com.hcc.qingfengpu.usersservice.domain.entity;


import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;


/**
* 角色模块许可表，无记录即拒绝
* @TableName iam_role_module
*/
@TableName(value ="iam_role_module")
@Data
public class RoleModule implements Serializable {

    /**
    * 角色编号
    */
    private String roleCode;
    /**
    * 被许可访问的模块编号
    */
    private String moduleCode;
}
