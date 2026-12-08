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
}
