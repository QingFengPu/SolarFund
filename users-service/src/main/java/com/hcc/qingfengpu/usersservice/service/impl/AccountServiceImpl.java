package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.auditclient.utils.AuditEventBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditObjectBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditUtil;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.constant.audit.AuditAction;
import com.hcc.qingfengpu.common.constant.audit.AuditDomain;
import com.hcc.qingfengpu.common.constant.audit.AuditObjectType;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.hcc.qingfengpu.common.constant.audit.AuditSummaryField;
import com.hcc.qingfengpu.common.constant.StatusConstants;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.common.utils.PageConvertor;
import com.hcc.qingfengpu.common.utils.UserContext;
import com.hcc.qingfengpu.usersservice.domain.dto.AccountDTO;
import com.hcc.qingfengpu.usersservice.domain.entity.Account;
import com.hcc.qingfengpu.usersservice.domain.entity.AccountRole;
import com.hcc.qingfengpu.usersservice.domain.entity.Role;
import com.hcc.qingfengpu.usersservice.domain.entity.Scope;
import com.hcc.qingfengpu.usersservice.domain.vo.AccountVO;
import com.hcc.qingfengpu.usersservice.mapper.*;
import com.hcc.qingfengpu.usersservice.service.AccountService;
import com.hcc.qingfengpu.usersservice.utils.ClearUtil;
import com.hcc.qingfengpu.usersservice.utils.JWTUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.NullNode;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.hcc.qingfengpu.common.constant.RedisConstants.*;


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

    private final AccountMapper accountMapper;

    private final RoleMapper  roleMapper;

    private final RoleModuleMapper  roleModuleMapper;

    private final ScopeMapper scopeMapper;

    private final RedisTemplate<String, Object> redisTemplate;

    private final ClearUtil clearUtil;

    private final AuditOutboxService auditOutboxService;

    private final AuditUtil auditUtil;


//    暂时用BCrypt加密
    @Override
    public AccountVO.LoginVO login(AccountDTO.LoginDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(
                AuditDomain.USER_SERVICE,
                ModuleConstants.M01,
                AuditAction.ACCOUNT_LOGIN
        );


        String username = params.getUsername();
        String password = params.getPassword();
        Account user = this.lambdaQuery().eq(Account::getUsername, username).one();

        if (user == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.NOT_FOUND_ACCOUNT));
        }
        Long userId = user.getId();

        if (!encoder.matches(password, user.getPassword())) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.PASSWORD_ERROR));
        }
        if (StatusConstants.DISABLED.equals(user.getStatus())) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.ACCOUNT_DISABLED));
        } else if (StatusConstants.PENDING.equals(user.getStatus())) {
            throw auditUtil.auditFailure(auditBuilder,
                    new ServiceException(ResultEnum.ACCOUNT_DISABLED,"该账号正在审核中··"));
        }

        //查询用户拥有的角色
        List<AccountRole> roleList = accountRoleMapper.selectRoleCodesByUserId(userId,true);
        if (roleList == null || roleList.isEmpty()) {
            throw auditUtil.auditFailure(auditBuilder,
                    new ServiceException(ResultEnum.DEFAULT_ERROR,"当前账号未分配任何有效角色，请联系管理员"));
        }
        List<String> roleListStr = roleList.stream().map(AccountRole::getRoleCode).toList();
        List<String> moduleList = roleModuleMapper.selectModuleCodesByRoleCodes(roleListStr);
        List<String> moduleScopesList = new ArrayList<>();
        // 5. 查数据范围并拼接（
        if (moduleList != null && !moduleList.isEmpty()) {
            List<Scope> scopes = scopeMapper.selectValidScopesByUser(userId, roleListStr, moduleList);
            moduleScopesList = scopes.stream()
                    .map(scope -> {
                        String scopeId = scope.getScopeId() != null ? scope.getScopeId().toString() : "0";
                        return scope.getModuleCode() + ":" + scope.getScopeType() + ":" + scopeId;
                    })
                    .distinct()
                    .collect(Collectors.toList());
        }
//        log.error(String.valueOf(moduleScopesList));
        String tokenId =  UUID.randomUUID().toString();
        String token = jwtUtil.createToken(userId, user.getDisplayName(), tokenId, roleListStr, moduleScopesList);

        redisTemplate.opsForSet().add(ACCOUNT_TOKEN+userId, tokenId);
        redisTemplate.expire(ACCOUNT_TOKEN+userId, ACCOUNT_TOKEN_TTL, TimeUnit.MINUTES);

        AccountVO.LoginVO loginVO = new AccountVO.LoginVO();
        Long expiresInSeconds = jwtUtil.getTokenExpiration() * 60;
        loginVO.setToken(token);
        loginVO.setExpiresIn(expiresInSeconds);
        // 构造审计事件

        auditBuilder
                .account(userId)
                .displayName(user.getDisplayName())
                .objects(List.of(AuditObjectBuilder.create(
                AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_ACCOUNT, userId.toString())));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());

        return loginVO;
    }
    @Transactional(rollbackFor = Exception.class)
    @Override
    public AccountVO register(AccountDTO.RegisterDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(
                AuditDomain.USER_SERVICE,
                ModuleConstants.M01,
                AuditAction.ACCOUNT_REGISTER
        );
        String password = params.getPassword();
        String username = params.getUsername();
        String displayName = params.getDisplayName();
        Long count = this.lambdaQuery().eq(Account::getUsername, username).count();
        if (count > 0) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.USER_EXISTS));
        }
        Account account = new Account();
        account.setUsername(username);
        account.setPassword(encoder.encode(password));
        account.setDisplayName(displayName);
//      初始化 待审核/未分配角色
        account.setStatus(StatusConstants.PENDING);
        account.setCreatedAt(LocalDateTime.now());
        if (!this.save(account)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }
        AccountVO registerVO = BeanConvertor.convert(account, AccountVO::new);

        auditBuilder.objects(List.of(AuditObjectBuilder.create(
                AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_ACCOUNT, account.getId().toString())))
                .after(Map.of(
                AuditSummaryField.ACCOUNT_ID, account.getId().toString(),
                AuditSummaryField.USERNAME, account.getUsername(),
                AuditSummaryField.DISPLAY_NAME, account.getDisplayName(),
                AuditSummaryField.STATUS, account.getStatus()))
                .displayName(account.getDisplayName());

        // 保存审计事件到 Outbox
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        return registerVO;
    }

    @Override
    public void logout() {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(
                AuditDomain.USER_SERVICE, ModuleConstants.M01, AuditAction.ACCOUNT_LOGOUT);
        Long accountId = UserContext.requireUser().accountId();
        clearUtil.clearAccountTokens(accountId);
        auditBuilder.objects(List.of(AuditObjectBuilder.create(AuditDomain.USER_SERVICE,
                AuditObjectType.OBJECT_ACCOUNT, accountId.toString())));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

    @Override
    public AccountVO.UserInfoVO getMyInfo() {
        Account account = this.getById(UserContext.getAccountId());
        if (account == null) {
            throw new ServiceException(ResultEnum.NOT_FOUND_ACCOUNT);
        }
        return  BeanConvertor.convert(account, AccountVO.UserInfoVO::new);
    }

    @Override
    public AccountVO.UserPermissionsVO getMyPermissions() {
        AccountVO.UserPermissionsVO userPermissionsVO =
                new AccountVO.UserPermissionsVO();
        userPermissionsVO.setAccountId(UserContext.getAccountId());
        List<Role> roleList = UserContext.getRoleCodes().stream()
                .map(roleMapper::selectById)
                .toList();
        userPermissionsVO.setRoleList(roleList);
        userPermissionsVO.setModuleScopes(UserContext.getModuleScopes());
        return userPermissionsVO;
    }

    @Override
    public PageResult<AccountVO> getAccounts(PageDTO pageDTO, String keyword, String status) {
        int pageNum = pageDTO.getPage() < 1 ? 1 : pageDTO.getPage();
        int pageSize = pageDTO.getSize() < 1 ? 10 : pageDTO.getSize();
        Page<Account> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Account> wrapper = new LambdaQueryWrapper<Account>()
                .eq(status != null, Account::getStatus, status)
                .like(keyword != null && !keyword.isBlank(),
                        Account::getDisplayName, keyword)
                .orderByDesc(Account::getCreatedAt);

        IPage<Account> accountPage = accountMapper.selectPage(page, wrapper);

        return PageConvertor.convert(accountPage, AccountVO::new);
    }

    @Override
    public AccountVO.UserDetailsVO getAccountsByIds(Long accountId) {
        Account account = this.lambdaQuery().eq(Account::getId, accountId).one();
        if (account == null) {
            throw new ServiceException(ResultEnum.NOT_FOUND_ACCOUNT);
        }
        AccountVO accountVO = BeanConvertor.convert(account, AccountVO::new);
        AccountVO.UserDetailsVO userDetailsVO = new AccountVO.UserDetailsVO();
        userDetailsVO.setAccount(accountVO);
        List<AccountRole> accountRoleList = accountRoleMapper.selectRoleCodesByUserId(accountId,true);
        List<Role> roleList = accountRoleList.stream()
                .map(AccountRole::getRoleCode)
                .map(roleMapper::selectById)
                .filter(Objects::nonNull)
                .toList();
        userDetailsVO.setRoleList(roleList);
        return userDetailsVO;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void setAccountStatus(Long accountId, String status) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(
                AuditDomain.USER_SERVICE, ModuleConstants.M01,
                Objects.equals(status, StatusConstants.DISABLED) ? AuditAction.ACCOUNT_DISABLE : AuditAction.ACCOUNT_UPDATE);
        //只能修改为停用或者启用
        if ((!StatusConstants.DISABLED.equals(status) && !StatusConstants.ACTIVE.equals(status) && !StatusConstants.PENDING.equals(status))) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED));
        }
        Account account = this.getById(accountId);
        if (account == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.NOT_FOUND_ACCOUNT));
        }
//        构建变化
        String previousStatus = account.getStatus();

        account.setStatus(status);
        if (!this.updateById(account)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }
        //如果状态修改后不为正常后，清空可用token
        if (!StatusConstants.ACTIVE.equals(status)) {
            clearUtil.clearAccountTokens(accountId);
        }

        auditBuilder.objects(List.of(AuditObjectBuilder.create(AuditDomain.USER_SERVICE,
                AuditObjectType.OBJECT_ACCOUNT, accountId.toString())));
        auditBuilder.before(Objects.equals(previousStatus, status) ? Map.of() : Map.of(
                AuditSummaryField.STATUS, previousStatus == null ? NullNode.getInstance() : previousStatus));
        auditBuilder.after(Objects.equals(previousStatus, status) ? Map.of() : Map.of(
                AuditSummaryField.STATUS, status));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }
}




