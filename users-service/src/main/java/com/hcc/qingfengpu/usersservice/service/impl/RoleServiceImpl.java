package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.usersservice.domain.entity.Role;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;
import com.hcc.qingfengpu.usersservice.service.RoleService;
import com.hcc.qingfengpu.usersservice.mapper.RoleMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_role(预设角色表)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role>
    implements RoleService{

    @Override
    public List<PermissionVO.RoleVO> getRoleList() {
        return this.list().stream()
                .map(role -> BeanConvertor.convert(role, PermissionVO.RoleVO::new))
                .toList();
    }

}




