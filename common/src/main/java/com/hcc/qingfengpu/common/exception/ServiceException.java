package com.hcc.qingfengpu.common.exception;

import com.hcc.qingfengpu.common.result.ResultEnum;
import lombok.Getter;

@Getter
public class ServiceException extends RuntimeException {
    private final int code;

    public ServiceException(ResultEnum bizCode) {
        super(bizCode.getMsg());
        this.code = bizCode.getCode();
    }

    public ServiceException(ResultEnum bizCode, String message) {
        super(message);
        this.code = bizCode.getCode();
    }

}
