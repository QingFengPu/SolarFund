package com.hcc.qingfengpu.api.dto;

import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class UserInfoDTO {
    private Long id;
    private String username;
    private String displayName;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<Role> roleList;
    @Data
    public static class Role {

        private String roleCode;

        private String roleName;

    }
}
