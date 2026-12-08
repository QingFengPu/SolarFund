package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.usersservice.domain.entity.Scope;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;
import com.hcc.qingfengpu.usersservice.service.ScopeService;
import com.hcc.qingfengpu.usersservice.mapper.ScopeMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_scope(模块范围授权表)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
public class ScopeServiceImpl extends ServiceImpl<ScopeMapper, Scope>
    implements ScopeService{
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
    public Boolean clearScopesByAssignmentId(Long assignmentId) {
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<Scope> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Scope::getAssignmentId, assignmentId)
                .and(w -> w.isNull(Scope::getValidTo)
                        .or()
                        .gt(Scope::getValidTo, now))
                .set(Scope::getValidTo, now);
        return this.baseMapper.update(null, wrapper) >= 0;
    }
}




