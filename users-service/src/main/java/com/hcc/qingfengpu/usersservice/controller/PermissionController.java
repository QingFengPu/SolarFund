package com.hcc.qingfengpu.usersservice.controller;


import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.Result;
import com.hcc.qingfengpu.usersservice.domain.dto.PermissionDTO;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;
import com.hcc.qingfengpu.usersservice.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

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

    @RequireModule("M01")
    @GetMapping("/roles")
    public Result<List<PermissionVO.RoleVO>> getRoleList(){
        List<PermissionVO.RoleVO> roleVOList = roleService.getRoleList();
        return Result.ok(roleVOList);
    }
    @RequireModule("M01")
    @GetMapping("/roles/{roleCode}/modules")
    public Result<PermissionVO.RoleModulesVO> getRoleModules(@PathVariable("roleCode") String roleCode){
        PermissionVO.RoleModulesVO roleModulesVO = roleModuleService.getRoleModules(roleCode);
        return Result.ok(roleModulesVO);
    }

    @RequireModule("M01")
    @GetMapping("/modules")
    public Result<List<PermissionVO.ModuleVO>> getModulesList(){
        List<PermissionVO.ModuleVO> modulesList = moduleService.getModulesList();
        return Result.ok(modulesList);
    }

    @RequireModule("M01")
    @GetMapping("/roles/{accountId}/assignments")
    public Result<List<PermissionVO.RoleAssignmentsVO>> getRoleAssignments(@PathVariable("accountId") Long accountId, @RequestParam(required = false) Boolean effectiveOnly){
        List<PermissionVO.RoleAssignmentsVO> roleAssignmentsVOList = accountRoleService.getRoleAssignments(accountId,effectiveOnly);
        return Result.ok(roleAssignmentsVOList);
    }


    @RequireModule("M01")
    @PostMapping("/roles/{accountId}/assignments")
    public Result<PermissionVO.RoleAssignmentsVO> setRoleAssignments(@PathVariable("accountId") Long accountId,@Valid @ModelAttribute PermissionDTO.RoleAssignmentsDTO roleAssignmentsDTO){
        PermissionVO.RoleAssignmentsVO roleAssignmentsVOList = accountRoleService.setRoleAssignments(accountId,roleAssignmentsDTO);
        return Result.ok(roleAssignmentsVOList);
    }

    @RequireModule("M01")
    @PostMapping("/roles/{accountId}/revoke/{assignmentId}")
    public Result<Void> revokeRoleAssignments(@PathVariable("accountId") Long accountId, @PathVariable("assignmentId") Long assignmentId){
        accountRoleService.revokeRoleAssignments(accountId,assignmentId);
        return Result.success();
    }

    @RequireModule("M01")
    @GetMapping("/roles/{accountId}/scopes/{assignmentId}")
    public Result<List<PermissionVO.ScopesVO>> getScopesById(@PathVariable("accountId") Long accountId,
                                                       @PathVariable("assignmentId") Long assignmentId,
                                                       @RequestParam(required = false) String moduleCode,
                                                       @RequestParam(required = false) Boolean effectiveOnly){
        List<PermissionVO.ScopesVO> scopesVO = scopeService.getScopesById(accountId,assignmentId,moduleCode,effectiveOnly);
        return Result.ok(scopesVO);
    }




}
