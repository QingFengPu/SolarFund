package com.hcc.qingfengpu.usersservice.domain.vo;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hcc.qingfengpu.common.dto.ModuleScope;
import com.hcc.qingfengpu.usersservice.domain.entity.Role;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
@JsonPropertyOrder({"id", "username", "displayName", "status", "createdAt"})
@Data
public class AccountVO {

    private Long id;
    private String username;
    private String displayName;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


    @JsonPropertyOrder({"token", "expiresIn"})
    @Data
    public static class LoginVO {
        private String token;
        private Long expiresIn;
    }

    @JsonPropertyOrder({"id", "username", "displayName", "status", "createdAt"})
    @Data
    public static class UserInfoVO {
        private Long id;
        private String username;
        private String displayName;
    }
    @JsonPropertyOrder({"accountId", "roleCodes", "moduleScopes"})
    @Data
    public static class UserPermissionsVO {
        private Long accountId;
        private List<Role> roleList;
        private List<ModuleScope> moduleScopes;
    }
    @JsonPropertyOrder({"account", "roleCodes"})
    @Data
    public static class UserDetailsVO{
        private AccountVO account;
        private List<Role> roleList;
    }



}
