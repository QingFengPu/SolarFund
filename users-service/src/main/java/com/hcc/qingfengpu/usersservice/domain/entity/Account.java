package com.hcc.qingfengpu.usersservice.domain.entity;


import java.io.Serializable;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
* 账号表
* @TableName iam_account
*/
@TableName(value ="iam_account")
@Data
public class Account implements Serializable {

    /**
    * 账号编号，主键
    */
    @TableId(type = IdType.AUTO)
    private Long id;
    /**
    * 登录名，唯一，入库前统一转小写
    */
    private String username;
    /**
    * 显示名称，界面展示用
    */
    private String displayName;
    /**
    * 密码强哈希，禁止明文/可逆加密
    */
    private String password;
    /**
    * 账号状态：DISABLED PENDING ACTIVE
    */
    private String status;
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

}
