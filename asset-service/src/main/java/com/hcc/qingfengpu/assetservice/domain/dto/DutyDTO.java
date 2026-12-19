package com.hcc.qingfengpu.assetservice.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DutyDTO {

    @Data
    public static class ResponsibleQueryDTO {

        private String duty;

        private Boolean effectiveOnly;
    }

    @Data
    public static class DutyQueryDTO {

        private Long accountId;

        private String targetType;

        private Long targetId;

        private String duty;

        private Boolean effectiveOnly;

    }

    // 指派负责人
    @Data
    public static class DutyAssignDTO {

        private Long accountId;

        private String targetType;

        private Long targetId;

        private String duty;

        private LocalDateTime validFrom;

    }

    // 结束负责人任期
    @Data
    public static class DutyEndDTO {

        private LocalDateTime validTo;

    }
}
