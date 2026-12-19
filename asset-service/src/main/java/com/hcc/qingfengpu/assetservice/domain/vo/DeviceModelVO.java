package com.hcc.qingfengpu.assetservice.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Map;

@Data
public class DeviceModelVO {

    private Long deviceModelId;

    private String deviceType;

    private String manufacturer;

    private String modelCode;

    private String status;


    // 设备型号详情
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class DeviceModelDetailVO extends DeviceModelVO {

        private Map<String, Object> specification;

    }

}