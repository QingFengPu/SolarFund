package com.hcc.qingfengpu.common.aspect;

import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.dto.UserInfo;
import com.hcc.qingfengpu.common.exception.ForbiddenException;
import com.hcc.qingfengpu.common.exception.UnauthorizedException;
import com.hcc.qingfengpu.common.utils.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * 模块权限切面
 * 自动拦截 @RequireModule 注解，校验用户是否拥有对应模块的访问权限
 *
 * <p>优先级：方法级注解 > 类级注解
 *
 * @author EnerAgent Team
 */
@Slf4j
@Aspect
@Component
@Order(1)  // 确保在事务等其他切面之前执行
public class ModulePermissionAspect {

    /**
     * 拦截所有标注了 @RequireModule 的方法
     */
    @Around("@annotation(com.hcc.qingfengpu.common.annotation.RequireModule) || " +
            "@within(com.hcc.qingfengpu.common.annotation.RequireModule)")
    public Object checkModulePermission(ProceedingJoinPoint joinPoint) throws Throwable {

        // 获取方法签名
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        // 优先获取方法级注解，如果没有则获取类级注解
        RequireModule requireModule = method.getAnnotation(RequireModule.class);
        if (requireModule == null) {
            requireModule = method.getDeclaringClass().getAnnotation(RequireModule.class);
        }

        String moduleCode = requireModule.value();
        String message = requireModule.message();

        // 从 UserContext 获取当前用户
        UserInfo user = UserContext.getUser();

        if (user == null) {
            throw new UnauthorizedException("");
        }

        // 检查是否有该模块权限
        if (!user.hasModule(moduleCode)) {
            throw new ForbiddenException(message);
        }

        // 权限校验通过，继续执行目标方法
        return joinPoint.proceed();
    }
}
