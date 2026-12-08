package com.hcc.qingfengpu.usersservice.service;

import com.hcc.qingfengpu.usersservice.domain.entity.RoleModule;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;

/**
* @author hcc64
* @description 针对表【iam_role_module(角色模块许可表，无记录即拒绝)】的数据库操作Service
* @createDate 2026-12-05 20:39:30
*/
public interface RoleModuleService extends IService<RoleModule> {

    PermissionVO.RoleModulesVO getRoleModules(String roleCode);
}
