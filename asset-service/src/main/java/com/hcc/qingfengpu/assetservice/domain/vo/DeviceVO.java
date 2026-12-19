package com.hcc.qingfengpu.assetservice.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class DeviceVO {

    private Long deviceId;

    private Long deviceModelId;

    private Long stationId;

    private String stationName;

    private String deviceCode;

    private String deviceType;

    private String manufacturer;

    private String modelCode;

    private String name;

    private String lifecycleStatus;


    // 设备详情
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class DeviceDetailVO extends DeviceVO {

        private Long regionId;

        private String regionName;

        private Long companyId;

        private String companyName;

        private Map<String, Object> parameters;

        private LocalDateTime commissionedAt;

        private LocalDateTime retiredAt;

    }


    // 设备归属历史
    @Data
    public static class DeviceHistoryVO {

        private Long placementId;

        private Long stationId;

        private String stationCode;

        private String stationName;

        private LocalDateTime validFrom;

        private LocalDateTime validTo;

    }


    // 设备关联信息
    @Data
    public static class DeviceRelationsVO {

        // 设备型号
        private Long deviceModelId;

        private String deviceType;

        private String manufacturer;

        private String modelCode;

        // 当前所属电站
        private Long stationId;

        private String stationCode;

        private String stationName;

        private Long regionId;

        private String regionName;

        // 设备负责人
        private List<DutyVO.ResponsibleVO> responsibles;

    }

}