package com.hcc.qingfengpu.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 模块权限注解
 * 用于方法或类级别，标识访问该资源需要的模块权限
 * @author QingFengPu
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireModule {

    /**
     * 模块编码，如 M01-M13
     * @return 模块编码
     */
    String value();

    /**
     * 权限不足时的提示信息
     * @return 错误提示信息
     */
    String message() default "无权限访问该模块";
}
