package com.hcc.qingfengpu.assetservice.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class StationDTO {

    // 电站分页查询
    @Data
    public static class StationQueryDTO {

        private String keyword;

        private String status;
    }

    // 新增电站
    @Data
    public static class StationSetDTO {

        private String name;

        private String location;

        private BigDecimal latitude;

        private BigDecimal longitude;

        private BigDecimal installedCapacityKw;

    }

}