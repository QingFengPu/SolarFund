package com.hcc.qingfengpu.usersservice.mapper;

import com.hcc.qingfengpu.usersservice.domain.entity.Account;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
* @author hcc64
* @description 针对表【iam_account(账号表)】的数据库操作Mapper
* @createDate 2026-12-05 20:39:30
* @Entity com.hcc.qingfengpu.usersservice.domain.entity.Account
*/
@Mapper
public interface AccountMapper extends BaseMapper<Account> {

}




