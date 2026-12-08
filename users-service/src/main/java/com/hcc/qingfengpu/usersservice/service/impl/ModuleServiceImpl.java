package com.hcc.qingfengpu.usersservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.usersservice.domain.entity.Module;
import com.hcc.qingfengpu.usersservice.domain.vo.PermissionVO;
import com.hcc.qingfengpu.usersservice.service.ModuleService;
import com.hcc.qingfengpu.usersservice.mapper.ModuleMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author hcc64
* @description 针对表【iam_module(功能模块表)】的数据库操作Service实现
* @createDate 2026-12-05 20:39:30
*/
@Service
public class ModuleServiceImpl extends ServiceImpl<ModuleMapper, Module>
    implements ModuleService{

    @Override
    public List<PermissionVO.ModuleVO> getModulesList() {
        return this.list().stream()
                .map(module -> BeanConvertor.convert(module, PermissionVO.ModuleVO::new))
                .toList();
    }
}




