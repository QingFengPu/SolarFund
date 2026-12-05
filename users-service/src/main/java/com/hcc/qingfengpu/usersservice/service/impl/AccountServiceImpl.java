package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.common.constant.status.AccountStatus;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.usersservice.domain.dto.AccountDTO;
import com.hcc.qingfengpu.usersservice.domain.entity.Account;
import com.hcc.qingfengpu.usersservice.domain.entity.Scope;
import com.hcc.qingfengpu.usersservice.domain.vo.AccountVO;
import com.hcc.qingfengpu.usersservice.mapper.*;
import com.hcc.qingfengpu.usersservice.service.AccountService;
import com.hcc.qingfengpu.usersservice.utils.JWTUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;


/**
* @author hcc64
* @description 针对表【iam_account(账号表)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
@RequiredArgsConstructor
public class AccountServiceImpl extends ServiceImpl<AccountMapper, Account>
    implements AccountService{

    private final JWTUtil jwtUtil;

    private final BCryptPasswordEncoder encoder;

    private final AccountRoleMapper accountRoleMapper;

    private final RoleModuleMapper  roleModuleMapper;

    private final ScopeMapper scopeMapper;


//    暂时用BCrypt加密
    @Override
    public AccountVO.LoginVO login(AccountDTO.LoginDTO params) {
        String username = params.getUsername();
        String password = params.getPassword();
        Account user = this.lambdaQuery().eq(Account::getUsername, username).one();

        if (user == null) {
            throw new ServiceException(ResultEnum.NOT_FOUND_ACCOUNT);
        }
        if (!encoder.matches(password, user.getPassword())) {
            throw new ServiceException(ResultEnum.PASSWORD_ERROR);
        }
        if (user.getStatus() != 1) {
            throw new ServiceException(ResultEnum.ACCOUNT_DISABLED);
        }
        Long userId = user.getId();
        //查询用户拥有的角色
        List<String> roleList = accountRoleMapper.selectRoleCodesByUserId(userId);
        if (roleList == null || roleList.isEmpty()) {
            throw new ServiceException(ResultEnum.DEFAULT_ERROR,"当前账号未分配任何有效角色，请联系管理员");
        }
        List<String> moduleList = roleModuleMapper.selectModuleCodesByRoleCodes(roleList);
        List<String> moduleScopesList = new ArrayList<>();
        // 5. 查数据范围并拼接（
        if (moduleList != null && !moduleList.isEmpty()) {
            List<Scope> scopes = scopeMapper.selectValidScopesByUser(userId, roleList, moduleList);
            moduleScopesList = scopes.stream()
                    .map(scope -> {
                        String scopeId = scope.getScopeId() != null ? scope.getScopeId().toString() : "0";
                        return scope.getModuleCode() + ":" + scope.getScopeType() + ":" + scopeId;
                    })
                    .distinct()
                    .collect(Collectors.toList());
        }

        String token = jwtUtil.createToken(userId,user.getDisplayName(),roleList,moduleScopesList);

        AccountVO.LoginVO loginVO = new AccountVO.LoginVO();
        Long expiresInSeconds = jwtUtil.getTokenExpiration() * 60;
        loginVO.setToken(token);
        loginVO.setExpiresIn(expiresInSeconds);
        return loginVO;
    }

    @Override
    public AccountVO.RegisterVO register(AccountDTO.RegisterDTO params) {
        String password = params.getPassword();
        String username = params.getUsername();
        String displayName = params.getDisplayName();
        Long count = this.lambdaQuery().eq(Account::getUsername, username).count();
        if (count > 0) {
            throw new ServiceException(ResultEnum.USER_EXISTS);
        }
        Account account = new Account();
        account.setUsername(username);
        account.setPassword(encoder.encode(password));
        account.setDisplayName(displayName);
//      初始化 待审核/未分配角色
        account.setStatus(AccountStatus.PENDING);
        account.setCreatedAt(LocalDateTime.now());
        if (!this.save(account)) {
            throw new ServiceException(ResultEnum.DEFAULT_ERROR);
        }
        AccountVO.RegisterVO registerVO = BeanConvertor.convert(account, AccountVO.RegisterVO::new);
        return registerVO;
    }
}




