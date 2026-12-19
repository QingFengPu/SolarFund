package com.hcc.qingfengpu.assetservice.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class StationVO {

    private Long stationId;

    private Long regionId;

    private String companyName;

    private String regionName;

    private String stationCode;

    private String name;

    private String status;


    // 电站详情
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class StationDetailVO extends StationVO {

        private String regionCode;

        private Long companyId;

        private String location;

        private BigDecimal latitude;

        private BigDecimal longitude;

        private BigDecimal installedCapacityKw;

        private LocalDateTime commissionedAt;

    }
}