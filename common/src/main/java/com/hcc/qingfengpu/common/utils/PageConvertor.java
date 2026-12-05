package com.hcc.qingfengpu.common.utils;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hcc.qingfengpu.common.result.PageResult;

import java.util.function.Supplier;

public class PageConvertor {
    private PageConvertor() {
    }

    /**
     * @param page           MyBatis-Plus 的分页查询结果
     * @param targetSupplier 目标对象的构造函数 (例如 UserVO::new)
     * @param <S>            源类型 (Entity/PO)
     * @param <T>            目标类型 (VO/DTO)
     */
    public static <S, T> PageResult<T> convert(IPage<S> page, Supplier<T> targetSupplier) {
        PageResult<T> result = new PageResult<>();

        // 1. 设置基础分页参数
        result.setPageNum((int) page.getCurrent());
        result.setPageSize((int) page.getSize());
        result.setTotal(page.getTotal());
        result.setTotalPages((int) page.getPages());

        // 2. 利用你现有的 BeanConvertor 转换列表数据
        // page.getRecords() 是源数据列表
        // targetSupplier 是目标对象构造器
        result.setList(BeanConvertor.convertList(page.getRecords(), targetSupplier));

        return result;
    }
}
