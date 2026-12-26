package com.hcc.qingfengpu.assetservice.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
public class RegionVO {

    private Long regionId;

    private Long companyId;

    private String regionCode;

    private String name;

    private String status;

    @EqualsAndHashCode(callSuper = true)
    @Data
    public static class RegionDetailVO extends RegionVO {


    }
}
