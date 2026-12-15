package com.hcc.qingfengpu.usersservice.controller;


import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.result.Result;
import com.hcc.qingfengpu.usersservice.domain.dto.PermissionDTO;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;
import com.hcc.qingfengpu.usersservice.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/permission")
@RequiredArgsConstructor
public class PermissionController {

    private final AccountService accountService;

    private final RoleService roleService;

    private final RoleModuleService roleModuleService;

    private final AccountRoleService  accountRoleService;

    private final ModuleService moduleService;

    private final ScopeService scopeService;

// 查询角色列表
    @RequireModule("M01")
    @GetMapping("/roles")
    public Result<List<PermissionVO.RoleVO>> getRoleList(){
        List<PermissionVO.RoleVO> roleVOList = roleService.getRoleList();
        return Result.ok(roleVOList);
    }
//  查询角色拥有的模块
    @RequireModule("M01")
    @GetMapping("/roles/{roleCode}/modules")
    public Result<PermissionVO.RoleModulesVO> getRoleModules(@PathVariable("roleCode") String roleCode){
        PermissionVO.RoleModulesVO roleModulesVO = roleModuleService.getRoleModules(roleCode);
        return Result.ok(roleModulesVO);
    }
//   查询 模块列表
    @RequireModule("M01")
    @GetMapping("/modules")
    public Result<List<PermissionVO.ModuleVO>> getModulesList(){
        List<PermissionVO.ModuleVO> modulesList = moduleService.getModulesList();
        return Result.ok(modulesList);
    }
// 查询用户的角色分配情况了
    @RequireModule("M01")
    @GetMapping("/accounts/{accountId}/assignments")
    public Result<List<PermissionVO.RoleAssignmentsVO>> getRoleAssignmentsList(@PathVariable("accountId") Long accountId, @RequestParam(required = false) Boolean effectiveOnly){
        List<PermissionVO.RoleAssignmentsVO> roleAssignmentsVOList = accountRoleService.getRoleAssignmentsList(accountId,effectiveOnly);
        return Result.ok(roleAssignmentsVOList);
    }
//  设置某个账户的角色分配
    @RequireModule("M01")
    @PostMapping("/accounts/{accountId}/assignments")
    public Result<PermissionVO.RoleAssignmentsVO> setRoleAssignments(@PathVariable("accountId") Long accountId,@Valid @ModelAttribute PermissionDTO.RoleAssignmentsDTO roleAssignmentsDTO , @RequestParam(required = false) Boolean forceLogout ){
        PermissionVO.RoleAssignmentsVO roleAssignmentsVOList = accountRoleService.setRoleAssignments(accountId,roleAssignmentsDTO,forceLogout);
        return Result.ok(roleAssignmentsVOList);
    }
//  解除某个账户的角色分配
    @RequireModule("M01")
    @DeleteMapping("/accounts/{accountId}/assignments/{assignmentId}")
    public Result<Void> revokeRoleAssignments(@PathVariable("accountId") Long accountId, @PathVariable("assignmentId") Long assignmentId, @Valid @RequestBody PermissionDTO.RevokeDTO revokeDTO){
        accountRoleService.revokeRoleAssignments(accountId, assignmentId, revokeDTO);
        return Result.success();
    }
//  查询某个账户的数据权限范围
    @RequireModule("M01")
    @GetMapping("/accounts/{accountId}/scopes/{assignmentId}")
    public Result<List<PermissionVO.ScopesVO>> getScopesById(@PathVariable("accountId") Long accountId,
                                                       @PathVariable("assignmentId") Long assignmentId,
                                                       @RequestParam(required = false) String moduleCode,
                                                       @RequestParam(required = false) Boolean effectiveOnly){
        List<PermissionVO.ScopesVO> scopesVO = scopeService.getScopesById(accountId,assignmentId,moduleCode,effectiveOnly);
        return Result.ok(scopesVO);
    }

//  设置某个角色的权限范围
    @RequireModule("M01")
    @PostMapping("/accounts/{accountId}/scopes/{assignmentId}")
    public Result<PermissionVO.ScopesVO> setScopesById(@PathVariable("accountId") Long accountId,
                                                             @PathVariable("assignmentId") Long assignmentId,
                                                            @Valid @ModelAttribute PermissionDTO.SetPermissionDTO param,
                                                            @RequestParam(required = false) Boolean forceLogout){
        PermissionVO.ScopesVO scopesVO = scopeService.setScopesById(accountId,assignmentId,param,forceLogout);
        return Result.ok(scopesVO);
    }
// 取消某个角色的权限范围
    @RequireModule("M01")
    @DeleteMapping("/accounts/{accountId}/scopes/{assignmentId}/{scopeId}")
    public Result<Void> revokeScopes(@PathVariable("accountId") Long accountId, @PathVariable("assignmentId") Long assignmentId,@PathVariable Long scopeId, @Valid @RequestBody PermissionDTO.RevokeDTO revokeDTO){
        scopeService.revokeScopes(accountId,assignmentId,scopeId,revokeDTO);
        return Result.success();
    }







}
