package com.hcc.qingfengpu.usersservice.mapper;

import com.hcc.qingfengpu.usersservice.domain.entity.Scope;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_scope(模块范围授权表)】的数据库操作Mapper
* @createDate 2026-12-05 20:39:30
* @Entity com.hcc.qingfengpu.usersservice.domain.entity.Scope
*/
@Mapper
public interface ScopeMapper extends BaseMapper<Scope> {
    List<Scope> selectValidScopesByUser(
            @Param("userId") Long userId,
            @Param("roleCodes") List<String> roleCodes,
            @Param("moduleCodes") List<String> moduleCodes
    );


    List<Scope> selectScopesById(
            @Param("accountId") Long accountId,
            @Param("assignmentId") Long assignmentId,
            @Param("moduleCode") String moduleCode,
            @Param("effectiveOnly") Boolean effectiveOnly
    );


}




