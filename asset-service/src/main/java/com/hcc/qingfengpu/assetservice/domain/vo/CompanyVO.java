package com.hcc.qingfengpu.assetservice.domain.vo;

import lombok.Data;

@Data
public class CompanyVO {
    private Long companyId;

    private String name;

    @Data
    public static class CompanyDetailVO {
        private Long companyId;

        private String companyCode;

        private String name;

        private String status;
    }

}
