package com.hcc.qingfengpu.usersservice.mapper;

import com.hcc.qingfengpu.usersservice.domain.entity.RoleModule;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_role_module(角色模块许可表，无记录即拒绝)】的数据库操作Mapper
* @createDate 2026-12-05 20:39:30
* @Entity com.hcc.qingfengpu.usersservice.domain.entity.RoleModule
*/
@Mapper
public interface RoleModuleMapper extends BaseMapper<RoleModule> {
    List<String> selectModuleCodesByRoleCodes(@Param("roleCodes") List<String> roleCodes);

    /**
     * 判断指定角色是否拥有指定模块的权限
     * @param roleCode 角色编码
     * @param moduleCode 模块编码
     * @return true 如果角色拥有该模块权限，false 否则
     */
    Integer selectCountByRoleAndModule(@Param("roleCode") String roleCode, @Param("moduleCode") String moduleCode);
}




