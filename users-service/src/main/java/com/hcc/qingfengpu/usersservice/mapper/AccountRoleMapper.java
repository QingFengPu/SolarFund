package com.hcc.qingfengpu.usersservice.mapper;

import com.hcc.qingfengpu.usersservice.domain.entity.AccountRole;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_account_role(账号角色任期表)】的数据库操作Mapper
* @createDate 2026-12-05 20:39:30
* @Entity com.hcc.qingfengpu.usersservice.domain.entity.AccountRole
*/
@Mapper
public interface AccountRoleMapper extends BaseMapper<AccountRole> {
    List<AccountRole> selectRoleCodesByUserId(@Param("userId") Long userId,@Param("effectiveOnly") Boolean effectiveOnly);
}




