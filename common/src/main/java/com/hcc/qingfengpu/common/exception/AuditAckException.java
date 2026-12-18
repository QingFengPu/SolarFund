package com.hcc.qingfengpu.common.exception;

import com.hcc.qingfengpu.common.result.ResultEnum;
import lombok.Getter;

@Getter
public class AuditAckException extends RuntimeException {
    private final int code;

    public AuditAckException(ResultEnum bizCode) {
        super(bizCode.getMsg());
        this.code = bizCode.getCode();
    }
}
