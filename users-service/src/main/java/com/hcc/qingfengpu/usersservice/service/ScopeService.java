package com.hcc.qingfengpu.usersservice.service;

import com.hcc.qingfengpu.usersservice.domain.dto.PermissionDTO;
import com.hcc.qingfengpu.usersservice.domain.entity.Scope;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_scope(模块范围授权表)】的数据库操作Service
* @createDate 2026-12-05 20:39:30
*/
public interface ScopeService extends IService<Scope> {

    List<PermissionVO.ScopesVO> getScopesById(Long accountId, Long assignmentId, String moduleCode, Boolean effectiveOnly);

    void clearScopesByAssignmentId(Long assignmentId);

    PermissionVO.ScopesVO setScopesById(Long accountId, Long assignmentId, PermissionDTO.SetPermissionDTO param, Boolean forceLogout);

    void revokeScopes(Long accountId, Long assignmentId, Long scopeId, PermissionDTO.RevokeDTO revokeDTO);
}
