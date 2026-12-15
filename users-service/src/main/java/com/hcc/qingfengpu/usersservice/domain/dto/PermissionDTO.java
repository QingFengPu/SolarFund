package com.hcc.qingfengpu.usersservice.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PermissionDTO {
    @Data
    public static class RoleAssignmentsDTO {
        @NotNull
        private String roleCode;
        @NotNull
        private LocalDateTime validFrom;

        private LocalDateTime validTo;
    }

    @Data
    public static class SetPermissionDTO {
        @NotNull
        private String moduleCode;
        @NotNull
        private Integer scopeType;
        @NotNull
        private Long scopeId;

        private LocalDateTime validFrom;

        private LocalDateTime validTo;
    }

    @Data
    public static class RevokeDTO {
        /**
         * 撤销时刻，默认为当前时间
         */
        private LocalDateTime revokeAt;

        /**
         * 是否立即强制下线用户
         */
        private Boolean forceLogout = true;
    }
}
