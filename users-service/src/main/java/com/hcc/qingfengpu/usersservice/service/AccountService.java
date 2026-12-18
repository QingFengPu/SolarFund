package com.hcc.qingfengpu.usersservice.service;

import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.usersservice.domain.dto.AccountDTO;
import com.hcc.qingfengpu.usersservice.domain.entity.Account;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.usersservice.domain.vo.AccountVO;
import jakarta.validation.Valid;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_account(账号表)】的数据库操作Service
* @createDate 2026-12-05 20:39:30
*/
public interface AccountService extends IService<Account> {

    AccountVO.LoginVO login(AccountDTO.LoginDTO params);

    AccountVO register(AccountDTO.RegisterDTO params);

    void logout();

    AccountVO.UserInfoVO getMyInfo();

    AccountVO.UserPermissionsVO getMyPermissions();

    PageResult<AccountVO>  getAccounts(@Valid PageDTO pageDTO, String keyword, Integer status);

    AccountVO.UserDetailsVO getAccountsByIds(Long accountId);

    void setAccountStatus(Long accountId, Integer status);
}
