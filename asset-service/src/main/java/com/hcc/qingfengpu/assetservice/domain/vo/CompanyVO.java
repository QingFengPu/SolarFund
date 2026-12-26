package com.hcc.qingfengpu.assetservice.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
public class CompanyVO {
    private Long companyId;

    private String companyCode;

    private String name;

    private String status;

    @EqualsAndHashCode(callSuper = true)
    @Data
    public static class CompanyDetailVO extends CompanyVO {

    }

}
