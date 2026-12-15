package com.hcc.qingfengpu.usersservice.service;

import com.hcc.qingfengpu.usersservice.domain.dto.PermissionDTO;
import com.hcc.qingfengpu.usersservice.domain.entity.AccountRole;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_account_role(账号角色任期表)】的数据库操作Service
* @createDate 2026-12-05 20:39:30
*/
public interface AccountRoleService extends IService<AccountRole> {

    List<PermissionVO.RoleAssignmentsVO> getRoleAssignmentsList(Long accountId, Boolean effectiveOnly);

    PermissionVO.RoleAssignmentsVO setRoleAssignments(Long accountId, PermissionDTO.RoleAssignmentsDTO roleAssignmentsDTO,Boolean forceLogout);

    void revokeRoleAssignments(Long accountId, Long assignmentId, PermissionDTO.RevokeDTO revokeDTO);

}

