package com.hcc.qingfengpu.assetservice.domain.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class StationDTO {

    // 电站分页查询
    @Data
    public static class StationQueryDTO {

        private Long regionId;

        private String keyword;

        private String status;
    }

    // 新增电站
    @Data
    public static class StationCreateDTO {

        private Long regionId;

        private String stationCode;

        private String name;

        private String location;

        private BigDecimal latitude;

        private BigDecimal longitude;

        private BigDecimal installedCapacityKw;

        private LocalDateTime commissionedAt;
    }

    // 修改电站
    @Data
    public static class StationUpdateDTO {

        private String name;

        private String location;

        private BigDecimal latitude;

        private BigDecimal longitude;

        private BigDecimal installedCapacityKw;

        private LocalDateTime commissionedAt;
    }
}