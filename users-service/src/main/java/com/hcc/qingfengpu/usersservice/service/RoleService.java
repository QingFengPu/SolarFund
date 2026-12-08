package com.hcc.qingfengpu.usersservice.service;

import com.hcc.qingfengpu.usersservice.domain.entity.Role;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_role(预设角色表)】的数据库操作Service
* @createDate 2026-12-05 20:39:30
*/
public interface RoleService extends IService<Role> {

    List<PermissionVO.RoleVO> getRoleList();

}
