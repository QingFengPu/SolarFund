package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.usersservice.domain.entity.Scope;
import com.hcc.qingfengpu.usersservice.service.ScopeService;
import com.hcc.qingfengpu.usersservice.mapper.ScopeMapper;
import org.springframework.stereotype.Service;

/**
* @author hcc64
* @description 针对表【iam_scope(模块范围授权表)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
public class ScopeServiceImpl extends ServiceImpl<ScopeMapper, Scope>
    implements ScopeService{

}




