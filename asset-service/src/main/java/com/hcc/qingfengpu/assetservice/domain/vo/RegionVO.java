package com.hcc.qingfengpu.assetservice.domain.vo;

import lombok.Data;
@Data
public class RegionVO {

    private Long regionId;

    private String name;

    @Data
    public static class RegionDetailVO {

        private Long regionId;

        private Long companyId;

        private String regionCode;

        private String name;

        private String status;
    }
}
