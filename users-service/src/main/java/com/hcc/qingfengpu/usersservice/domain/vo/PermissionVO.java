package com.hcc.qingfengpu.usersservice.domain.vo;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hcc.qingfengpu.usersservice.domain.entity.Module;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
@Data
public class PermissionVO {
    @Data
    public static class RoleVO{
        private String roleCode;
        private String roleName;
    }

    @JsonPropertyOrder({"roleCode", "roleName","moduleList"})
    @Data
    public static class RoleModulesVO{
        private String roleCode;
        private String roleName;
        private List<Module> moduleList;
    }

    @Data
    public static class ModuleVO{
        private String moduleCode;
        private String moduleName;
    }
    @JsonPropertyOrder({"id", "accountId","roleCode","validFrom","validTo","effective"})
    @Data
    public static class RoleAssignmentsVO{
        private Long id;
        private Long accountId;
        private String roleCode;
        private LocalDateTime validFrom;
        private LocalDateTime validTo;
        private Boolean effective;
    }

    @JsonPropertyOrder({"id", "assignmentId","roleCode","moduleCode","scopeType","scopeId","validFrom","validTo","effective"})
    @Data
    public static class ScopesVO{
        private Long id;
        private Long assignmentId;
        private String roleCode;
        private String moduleCode;
        private String scopeType;
        private Long scopeId;
        private LocalDateTime validFrom;
        private LocalDateTime validTo;
        private Boolean effective;
    }
}
