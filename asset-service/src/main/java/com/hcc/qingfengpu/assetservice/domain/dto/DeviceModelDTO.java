package com.hcc.qingfengpu.assetservice.domain.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.Map;

@Data
public class DeviceModelDTO {

    // 设备型号分页查询
    @Data
    public static class DeviceModelQueryDTO {

        private String deviceType;

        private String keyword;

        private String status;

    }

    // 新增设备型号
    @Data
    public static class DeviceModelCreateDTO {

        private String deviceType;

        private String manufacturer;

        private String modelCode;

        private Map<String, Object> specification;

    }

    // 修改设备型号
    @Data
    public static class DeviceModelUpdateDTO {

        private String manufacturer;

        private String modelCode;

        private Map<String, Object> specification;

        private String status;

    }

}