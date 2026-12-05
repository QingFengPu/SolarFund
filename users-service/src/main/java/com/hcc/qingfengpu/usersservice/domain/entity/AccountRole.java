package com.hcc.qingfengpu.usersservice.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

import java.time.LocalDateTime;
import java.util.Date;

@TableName(value ="iam_account_role")
@Data
public class AccountRole implements Serializable {

    /**
    * 分配编号，主键
    */
    @TableId(type = IdType.AUTO)
    private Long id;
    /**
    * 被分配角色的账号编号
    */
    private Long accountId;
    /**
    * 取得的角色编号
    */
    private String roleCode;
    /**
    * 任期开始时刻
    */
    private LocalDateTime validFrom;
    /**
    * 任期结束时刻，空表示未截止
    */
    private LocalDateTime validTo;

}
