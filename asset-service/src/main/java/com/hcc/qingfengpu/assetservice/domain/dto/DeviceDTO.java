package com.hcc.qingfengpu.assetservice.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class DeviceDTO {

    @Data
    public static class StationDeviceQueryDTO {

        private String deviceType;

        private String lifecycleStatus;
    }

    // 设备分页查询
    @Data
    public static class DeviceQueryDTO {

        private Long stationId;

        private Long regionId;

        private String deviceType;

        private String keyword;

        private String lifecycleStatus;

    }

    // 新增设备
    @Data
    public static class DeviceCreateDTO {

        private String deviceCode;

        private Long deviceModelId;

        private String name;

        private Map<String, Object> parameters;

        private Long stationId;

    }

    // 修改设备
    @Data
    public static class DeviceUpdateDTO {

        private String name;

        private Long deviceModelId;

        private Map<String, Object> parameters;

        private String lifecycleStatus;

    }

    // 设备退役
    @Data
    public static class DeviceRetireDTO {

        private LocalDateTime retiredAt;

    }

    // 设备转移电站
    @Data
    public static class DeviceTransferDTO {

        private Long targetStationId;

        private LocalDateTime effectiveAt;

    }
}
