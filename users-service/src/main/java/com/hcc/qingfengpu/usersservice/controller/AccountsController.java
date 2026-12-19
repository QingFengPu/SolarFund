package com.hcc.qingfengpu.usersservice.controller;


import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.Result;
import com.hcc.qingfengpu.usersservice.domain.dto.AccountDTO;
import com.hcc.qingfengpu.usersservice.domain.vo.AccountVO;
import com.hcc.qingfengpu.usersservice.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountsController {

    private final AccountService accountService;
//  登录
    @PostMapping("/login")
    public Result<AccountVO.LoginVO> login(@Valid @RequestBody AccountDTO.LoginDTO params){
        AccountVO.LoginVO loginVO = accountService.login(params);
        return Result.ok(loginVO);
    }
// 注册
    @PostMapping("/register")
    public Result<AccountVO> register(@Valid @RequestBody AccountDTO.RegisterDTO params){
        AccountVO registerVO = accountService.register(params);
        return Result.ok(registerVO);
    }
//  退出登入
    @PostMapping("/logout")
    public Result<Void> logout(){
        accountService.logout();
        return Result.success();
    }
//   获取用户信息
    @GetMapping("/me")
    public Result<AccountVO.UserInfoVO> getMyInfo(){
        AccountVO.UserInfoVO userInfoVO = accountService.getMyInfo();
        return Result.ok(userInfoVO);
    }
//   获取用户权限
    @GetMapping("/permissions")
    public Result<AccountVO.UserPermissionsVO> getPermission(){
        AccountVO.UserPermissionsVO userPermissionsVO = accountService.getMyPermissions();
        return Result.ok(userPermissionsVO);
    }

//    分页查询账号
    @RequireModule(ModuleConstants.M01)
    @GetMapping("/accounts")
    public PageResult<AccountVO> getAccounts(@Valid @ModelAttribute PageDTO pageDTO,@RequestParam(required = false) String keyword,@RequestParam(required = false) String status){
        PageResult<AccountVO> accountListVO = accountService.getAccounts(pageDTO,keyword,status);
        return accountListVO;
    }

//    查询账号详情
    @RequireModule(ModuleConstants.M01)
    @GetMapping("/accounts/{accountId}")
    public Result<AccountVO.UserDetailsVO> getAccountsByIds(@PathVariable("accountId") Long accountId){
        AccountVO.UserDetailsVO userDetailsVO = accountService.getAccountsByIds(accountId);
        return Result.ok(userDetailsVO);
    }
   /*
  修改账号基本信息(后续加上一下基本信息再实现)
  */


//  修改账号状态
    @RequireModule(ModuleConstants.M01)
    @PostMapping("/accounts/{accountId}/status")
    public Result<Void> setAccountStatus(@PathVariable("accountId") Long accountId,@RequestParam String status){
        accountService.setAccountStatus(accountId,status);
        return Result.success();
    }

}
