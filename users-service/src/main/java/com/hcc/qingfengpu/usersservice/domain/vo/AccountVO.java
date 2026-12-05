package com.hcc.qingfengpu.usersservice.domain.vo;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

import java.time.LocalDateTime;

public class AccountVO {
    @JsonPropertyOrder({"token", "expiresIn"})
    @Data
    public static class LoginVO {
        private String token;
        private Long expiresIn;
    }

    @JsonPropertyOrder({"id", "username", "displayName", "status", "createdAt"})
    @Data
    public static class RegisterVO {
        private Long id;
        private String username;
        private String displayName;
        private Integer status;
        private LocalDateTime createdAt;
    }
}
