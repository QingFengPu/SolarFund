package com.hcc.qingfengpu.usersservice.controller;


import com.hcc.qingfengpu.common.result.Result;
import com.hcc.qingfengpu.usersservice.domain.dto.AccountDTO;
import com.hcc.qingfengpu.usersservice.domain.vo.AccountVO;
import com.hcc.qingfengpu.usersservice.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public Result<AccountVO.RegisterVO> register(@Valid @RequestBody AccountDTO.RegisterDTO params){
        AccountVO.RegisterVO registerVO = accountService.register(params);
        return Result.ok(registerVO);
    }

}
