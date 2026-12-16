package com.hcc.qingfengpu.common.result;


import lombok.Getter;

@Getter
public enum ResultEnum {
    //默认错误
    DEFAULT_ERROR(999, "系统异常，请稍后重试"),
    WRITE_DATABASE_ERROR(998,"写入数据库错误"),
    RADE_DATABASE_ERROR(997,"读取数据库错误"),

    SUCCESS(200,"操作成功"),
    FAIL(500,"操作失败"),


    ERROR_PATH(405,"访问路径不存在"),
    MethodNotSupported(406,"请求方式错误"),
    VALIDATE_FAILED(407, "参数检验失败"),

    NOT_FOUND_ACCOUNT(411,"用户不存在"),
    PASSWORD_ERROR(412,"密码错误"),
    ACCOUNT_DISABLED(413,"此账号已停用"),
    USER_EXISTS(414,"用户名已存在"),
    RELATION_ACCOUNT_ERROR(415,"无法关联相关用户"),

    UNAUTHORIZED(401, "暂未登录或token已经过期"),
    FORBIDDEN(403, "没有相关权限"),

    AUDIT_SEND_ERROR(416,"审计日志发送出现异常");



    private final int code;
    private final String msg;

    ResultEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
