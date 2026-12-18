package com.hcc.qingfengpu.common.exception;

import com.hcc.qingfengpu.common.result.Result;
import com.hcc.qingfengpu.common.result.ResultEnum;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Objects;
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    //    业务异常
    @ExceptionHandler(ServiceException.class)
    public Result<Void> handleServiceException(ServiceException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.fail(e.getCode(), e.getMessage());
    }

    //    参数校验异常（@RequestBody + @Valid）
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidException(MethodArgumentNotValidException e, HttpServletResponse response) {
        String msg = Objects.requireNonNull(e.getBindingResult()
                        .getFieldError())
                .getDefaultMessage();
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.fail(ResultEnum.VALIDATE_FAILED.getCode(), msg);
    }

    //    参数绑定校验异常（@ModelAttribute + @Valid，Query 参数）
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e, HttpServletResponse response) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String msg = fieldError != null
                ? fieldError.getDefaultMessage()
                : ResultEnum.VALIDATE_FAILED.getMsg();
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.fail(ResultEnum.VALIDATE_FAILED.getCode(), msg);
    }
    // JSON请求体类型不匹配
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleHttpMessageNotReadable(HttpMessageNotReadableException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.fail(ResultEnum.VALIDATE_FAILED.getCode(), "请求参数类型错误，请检查数据格式");
    }
    //    传给某个方法的参数不符合要求
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgumentException(IllegalArgumentException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.fail(ResultEnum.VALIDATE_FAILED.getCode(), e.getMessage());
    }
    //请求类型错误
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        return Result.fail(ResultEnum.MethodNotSupported);
    }
    //请求路径不存在
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResourceFoundException(NoResourceFoundException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        return Result.fail(ResultEnum.ERROR_PATH);
    }

    //用户未登录或 Token 无效时抛出
    @ExceptionHandler(UnauthorizedException.class)
    public Result<Void> handleUnauthorizedException(UnauthorizedException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        return Result.fail(ResultEnum.UNAUTHORIZED);
    }

    //模块级权限不足
    @ExceptionHandler(ForbiddenException.class)
    public Result<Void> handleForbiddenException(ForbiddenException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return Result.fail(ResultEnum.FORBIDDEN);
    }

    @ExceptionHandler(AuditAckException.class)
    public Result<Void> handleAuditAckException(AuditAckException e, HttpServletResponse response) {
        log.error("ACK处理失败：{}", e.getMessage());
        return Result.fail(ResultEnum.AUDIT_SEND_ERROR);
    }


    // 异常
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletResponse response) {
        log.error(e.getMessage(), e);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        return Result.fail(ResultEnum.DEFAULT_ERROR);
    }
}
