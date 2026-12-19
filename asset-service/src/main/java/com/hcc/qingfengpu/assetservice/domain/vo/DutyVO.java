package com.hcc.qingfengpu.assetservice.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DutyVO {

    // 电站负责人
    @Data
    public static class ResponsibleVO {

        private Long assignmentId;

        private Long accountId;

        private String displayName;

        private String targetType;

        private Long targetId;

        private String targetName;

        private String duty;

        private LocalDateTime validFrom;

        private LocalDateTime validTo;

        private Boolean effective;
    }
}