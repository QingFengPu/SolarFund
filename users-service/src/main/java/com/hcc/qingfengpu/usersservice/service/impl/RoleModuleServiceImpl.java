package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.usersservice.domain.entity.RoleModule;
import com.hcc.qingfengpu.usersservice.service.RoleModuleService;
import com.hcc.qingfengpu.usersservice.mapper.RoleModuleMapper;
import org.springframework.stereotype.Service;

/**
* @author hcc64
* @description 针对表【iam_role_module(角色模块许可表，无记录即拒绝)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
public class RoleModuleServiceImpl extends ServiceImpl<RoleModuleMapper, RoleModule>
    implements RoleModuleService{

}




