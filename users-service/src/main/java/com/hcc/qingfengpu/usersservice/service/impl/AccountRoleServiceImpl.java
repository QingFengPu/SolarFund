package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.common.constant.status.AccountStatus;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.usersservice.domain.dto.PermissionDTO;
import com.hcc.qingfengpu.usersservice.domain.entity.Account;
import com.hcc.qingfengpu.usersservice.domain.entity.AccountRole;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;
import com.hcc.qingfengpu.usersservice.mapper.AccountMapper;
import com.hcc.qingfengpu.usersservice.mapper.RoleMapper;
import com.hcc.qingfengpu.usersservice.service.AccountRoleService;
import com.hcc.qingfengpu.usersservice.mapper.AccountRoleMapper;
import com.hcc.qingfengpu.usersservice.service.AccountService;
import com.hcc.qingfengpu.usersservice.service.ScopeService;
import com.hcc.qingfengpu.usersservice.utils.ClearUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_account_role(账号角色任期表)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
@RequiredArgsConstructor
public class AccountRoleServiceImpl extends ServiceImpl<AccountRoleMapper, AccountRole>
    implements AccountRoleService{

    private final RoleMapper roleMapper;

    private final AccountMapper accountMapper;

    private final ClearUtil clearUtil;

    private final ScopeService scopeService;

    private final AccountService  accountService;

    @Override
    public List<PermissionVO.RoleAssignmentsVO> getRoleAssignmentsList(Long accountId, Boolean effectiveOnly) {

        List<AccountRole> accountRoles = this.baseMapper.selectRoleCodesByUserId(accountId, effectiveOnly);
        LocalDateTime now = LocalDateTime.now();
        return accountRoles.stream().map(accountRole -> {
            PermissionVO.RoleAssignmentsVO roleAssignmentsVO =
                    BeanConvertor.convert(accountRole, PermissionVO.RoleAssignmentsVO::new);
            boolean effective = !accountRole.getValidFrom().isAfter(now)
                    && (accountRole.getValidTo() == null
                    || accountRole.getValidTo().isAfter(now));
            roleAssignmentsVO.setEffective(effective);
            return roleAssignmentsVO;
        }).toList();

    }

    @Override
    public PermissionVO.RoleAssignmentsVO setRoleAssignments(Long accountId, PermissionDTO.RoleAssignmentsDTO param,Boolean forceLogout) {

        if (param.getValidTo() != null &&
                !param.getValidTo().isAfter(param.getValidFrom())) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED);
        }
        // 检查角色是否存在
        if (roleMapper.selectById(param.getRoleCode()) == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED,"不存在的角色");
        }
        AccountRole accountRole = BeanConvertor.convert(param,AccountRole::new);
        accountRole.setAccountId(accountId);
        if (this.baseMapper.insert(accountRole) == 0){
            throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
        }
        PermissionVO.RoleAssignmentsVO roleAssignmentsVO = BeanConvertor.convert(accountRole, PermissionVO.RoleAssignmentsVO::new);
        roleAssignmentsVO.setEffective(true);
        //分配角色后账户退出
        if (forceLogout == null || forceLogout){
            clearUtil.clearAccountTokens(accountId);
        }
        return roleAssignmentsVO;

    }
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void revokeRoleAssignments(Long accountId, Long assignmentId, PermissionDTO.RevokeDTO revokeDTO) {
        boolean forceLogout = revokeDTO == null || revokeDTO.getForceLogout() == null || revokeDTO.getForceLogout();
        LocalDateTime revokeAt = revokeDTO != null ? revokeDTO.getRevokeAt() : null;
        // 默认立即生效
        Account account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new ServiceException(ResultEnum.NOT_FOUND_ACCOUNT);
        }
        AccountRole accountRole = this.getById(assignmentId);
        if (accountRole == null || !accountRole.getAccountId().equals(accountId)) {
            throw new ServiceException(ResultEnum.DEFAULT_ERROR);
        }
        if (accountRole.getValidTo() != null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED);
        }
        LocalDateTime now = LocalDateTime.now();
        if(revokeAt == null || revokeAt.isBefore(now)) {
            revokeAt = now;
        }
        if (revokeAt.isBefore(accountRole.getValidFrom())) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED);
        }
        accountRole.setValidTo(revokeAt);
        if (!this.updateById(accountRole)) {
            throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
        }
//      结束任期需要同步结束所有对应的scopes
        scopeService.clearScopesByAssignmentId(assignmentId);

        // 撤销角色后，根据是否还有有效角色更新账号状态
        long count = this.lambdaQuery().eq(AccountRole::getAccountId, accountId).le(AccountRole::getValidFrom, now)
                .and(wrapper -> wrapper
                        .isNull(AccountRole::getValidTo)
                        .or()
                        .gt(AccountRole::getValidTo, now))
                .count();
        // 如果选择立即生效或者用户没有其他有效角色，才清除Token
        if (forceLogout || count == 0) {
            clearUtil.clearAccountTokens(accountId);
        }
        // 如果没有有效角色，将账户设置为PENDING
        if (count == 0) {
            accountService.setAccountStatus(accountId, AccountStatus.PENDING);
        }
    }

}




