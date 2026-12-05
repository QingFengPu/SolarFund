package com.hcc.qingfengpu.usersservice.domain.entity;
import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
* 功能模块表
* @TableName iam_module
*/
@TableName(value ="iam_module")
@Data
public class Module implements Serializable {

    /**
    * 模块编号 M01~M13，主键
    */
    @TableId
    private String moduleCode;
    /**
    * 模块业务名称
    */
    private String moduleName;

}
