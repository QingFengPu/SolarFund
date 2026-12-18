package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.usersservice.domain.dto.PermissionDTO;
import com.hcc.qingfengpu.usersservice.domain.entity.AccountRole;
import com.hcc.qingfengpu.usersservice.domain.entity.Scope;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;
import com.hcc.qingfengpu.usersservice.mapper.AccountRoleMapper;
import com.hcc.qingfengpu.usersservice.mapper.RoleModuleMapper;
import com.hcc.qingfengpu.usersservice.service.ScopeService;
import com.hcc.qingfengpu.usersservice.mapper.ScopeMapper;
import com.hcc.qingfengpu.usersservice.utils.ClearUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.NullNode;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
* @author hcc64
* @description 针对表【iam_scope(模块范围授权表)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
@RequiredArgsConstructor
public class ScopeServiceImpl extends ServiceImpl<ScopeMapper, Scope>
    implements ScopeService{

    private final AccountRoleMapper accountRoleMapper;

    private final ClearUtil clearUtil;

    private final RoleModuleMapper roleModuleMapper;

    private final AuditOutboxService auditOutboxService;

    private final AuditUtil auditUtil;


    @Override
    public List<PermissionVO.ScopesVO> getScopesById(Long accountId, Long assignmentId, String moduleCode, Boolean effectiveOnly) {
        List<Scope> scopes = this.baseMapper.selectScopesById(accountId, assignmentId, moduleCode, effectiveOnly);
        LocalDateTime now = LocalDateTime.now();
        return scopes.stream().map(scope -> {
            PermissionVO.ScopesVO scopesVO =
                    BeanConvertor.convert(scope, PermissionVO.ScopesVO::new);
            boolean effective = !scope.getValidFrom().isAfter(now)
                    && (scope.getValidTo() == null
                    || scope.getValidTo().isAfter(now));
            scopesVO.setEffective(effective);

            return scopesVO;
        }).toList();
    }

    @Override
    public void clearScopesByAssignmentId(Long assignmentId) {
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<Scope> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Scope::getAssignmentId, assignmentId)
                .and(w -> w.isNull(Scope::getValidTo)
                        .or()
                        .gt(Scope::getValidTo, now))
                .set(Scope::getValidTo, now);
        this.baseMapper.update(null, wrapper);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public PermissionVO.ScopesVO setScopesById(Long accountId, Long assignmentId, PermissionDTO.SetPermissionDTO param, Boolean forceLogout) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(
                AuditDomain.USER_SERVICE,
                ModuleConstants.MODULE_M01,
                AuditAction.SCOPE_CREATE);
        //查询AccountRoleMapper得到关联
        AccountRole accountRole = accountRoleMapper.selectById(assignmentId);
        if (accountRole == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.RADE_DATABASE_ERROR));
        }
        if (!accountRole.getAccountId().equals(accountId)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.RELATION_ACCOUNT_ERROR));
        }
//        判断模块是否匹配（直接查询而不是获取全量模块列表）
        String moduleCode = param.getModuleCode();
        Integer count = roleModuleMapper.selectCountByRoleAndModule(accountRole.getRoleCode(), moduleCode);
        if (count == null || count == 0) {
            throw auditUtil.auditFailure(auditBuilder,
                    new ServiceException(ResultEnum.VALIDATE_FAILED, "所选模块与角色不匹配"));
        }

        //日期判断
        LocalDateTime validFrom = param.getValidFrom();
        LocalDateTime validTo = param.getValidTo();
        if (validTo != null && validTo.isBefore(validFrom)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED,"所选日期错误"));
        }
        //scopeType 与 scopeId 组合必须合法；公司、地区、电站对象必须存在（暂空）
        Scope scope = BeanConvertor.convert(param, Scope::new);
        scope.setAssignmentId(assignmentId);
        scope.setRoleCode(accountRole.getRoleCode());
        if(!this.save(scope)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }
        PermissionVO.ScopesVO scopesVO = BeanConvertor.convert(scope, PermissionVO.ScopesVO::new);
        scopesVO.setEffective(true);
        boolean force = forceLogout == null || forceLogout;
        //强制下线
        if (force) {
            clearUtil.clearAccountTokens(accountId);
        }
        auditBuilder.objects(List.of(
                AuditObjectBuilder.create(AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_ACCOUNT,
                        accountId.toString()),
                AuditObjectBuilder.create(AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_ROLE,
                        accountRole.getRoleCode()),
                AuditObjectBuilder.create(AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_ACCOUNT_ROLE,
                        assignmentId.toString()),
                AuditObjectBuilder.create(AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_SCOPE,
                        scope.getId().toString())));
        auditBuilder.after(Map.of(
                AuditSummaryField.MODULE_CODE, scope.getModuleCode(),
                AuditSummaryField.SCOPE_TYPE, scope.getScopeType() == null ? NullNode.getInstance() : scope.getScopeType(),
                AuditSummaryField.SCOPE_ID, scope.getScopeId() == null ? NullNode.getInstance() : scope.getScopeId(),
                AuditSummaryField.VALID_FROM, scope.getValidFrom() == null ? NullNode.getInstance() : scope.getValidFrom(),
                AuditSummaryField.VALID_TO, scope.getValidTo() == null ? NullNode.getInstance() : scope.getValidTo()));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        return scopesVO;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void revokeScopes(Long accountId, Long assignmentId, Long scopeId, PermissionDTO.RevokeDTO revokeDTO) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(
                AuditDomain.USER_SERVICE, ModuleConstants.MODULE_M01, AuditAction.SCOPE_REVOKE);
        boolean forceLogout = revokeDTO == null || revokeDTO.getForceLogout() == null || revokeDTO.getForceLogout();
        LocalDateTime revokeAt = revokeDTO != null ? revokeDTO.getRevokeAt() : null;
        // 查询Scope
        Scope scope = this.getById(scopeId);
        if (scope == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.RADE_DATABASE_ERROR));
        }
        // 判断Scope是否属于指定的角色关联
        if (!assignmentId.equals(scope.getAssignmentId())) {
            throw auditUtil.auditFailure(auditBuilder,
                    new ServiceException(ResultEnum.VALIDATE_FAILED, "权限范围与角色关联不匹配"));
        }
        // 查询AccountRoleMapper得到关联
        AccountRole accountRole = accountRoleMapper.selectById(scope.getAssignmentId());
        if (accountRole == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.RADE_DATABASE_ERROR));
        }
        if (!accountId.equals(accountRole.getAccountId())) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.RELATION_ACCOUNT_ERROR));
        }
        // 校验撤销时间
        LocalDateTime now = LocalDateTime.now();
        if (revokeAt == null || revokeAt.isBefore(now)) {
            revokeAt = now;
        }
        LocalDateTime previousValidTo = scope.getValidTo();
        scope.setValidTo(revokeAt);
        if (!this.updateById(scope)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }
        //强制下线
        if (forceLogout) {
            clearUtil.clearAccountTokens(accountId);
        }
        auditBuilder.objects(List.of(
                AuditObjectBuilder.create(AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_ACCOUNT,
                        accountId.toString()),
                AuditObjectBuilder.create(AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_ROLE,
                        accountRole.getRoleCode()),
                AuditObjectBuilder.create(AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_ACCOUNT_ROLE,
                        assignmentId.toString()),
                AuditObjectBuilder.create(AuditDomain.USER_SERVICE, AuditObjectType.OBJECT_SCOPE,
                        scopeId.toString())));
        auditBuilder.before(Objects.equals(previousValidTo, scope.getValidTo()) ? Map.of() : Map.of(
                AuditSummaryField.VALID_TO, previousValidTo == null ? NullNode.getInstance() : previousValidTo));
        auditBuilder.after(Objects.equals(previousValidTo, scope.getValidTo()) ? Map.of() : Map.of(
                AuditSummaryField.VALID_TO, scope.getValidTo()));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

}




