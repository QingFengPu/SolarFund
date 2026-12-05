package com.hcc.qingfengpu.usersservice.domain.dto;

import com.hcc.qingfengpu.usersservice.domain.entity.Role;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

public class AccountDTO {
    @Data
    public static class LoginDTO {
        @NotNull
        private String username;
        @NotNull
        private String password;
    }

    @Data
    public static class RegisterDTO {
        @NotNull
        private String username;
        @NotNull
        private String displayName;
        @NotNull
        private String password;
    }
}
