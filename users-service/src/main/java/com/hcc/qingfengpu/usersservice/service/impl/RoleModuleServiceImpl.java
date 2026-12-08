package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.usersservice.domain.entity.Module;
import com.hcc.qingfengpu.usersservice.domain.entity.Role;
import com.hcc.qingfengpu.usersservice.domain.entity.RoleModule;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;
import com.hcc.qingfengpu.usersservice.mapper.ModuleMapper;
import com.hcc.qingfengpu.usersservice.mapper.RoleMapper;
import com.hcc.qingfengpu.usersservice.service.RoleModuleService;
import com.hcc.qingfengpu.usersservice.mapper.RoleModuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_role_module(角色模块许可表，无记录即拒绝)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
@RequiredArgsConstructor
public class RoleModuleServiceImpl extends ServiceImpl<RoleModuleMapper, RoleModule>
    implements RoleModuleService{

    private final ModuleMapper moduleMapper;

    private final RoleMapper roleMapper;
    @Override
    public PermissionVO.RoleModulesVO getRoleModules(String roleCode) {
        Role role = roleMapper.selectById(roleCode);
        List<String> moduleCodes = this.lambdaQuery()
                .eq(RoleModule::getRoleCode, roleCode)
                .list()
                .stream()
                .map(RoleModule::getModuleCode)
                .toList();
        List<Module> moduleList = moduleMapper.selectByIds(moduleCodes);
        PermissionVO.RoleModulesVO roleModulesVO = new PermissionVO.RoleModulesVO();
        roleModulesVO.setRoleCode(roleCode);
        roleModulesVO.setRoleName(role.getRoleName());
        roleModulesVO.setModuleList(moduleList);
        return roleModulesVO;
    }
}




