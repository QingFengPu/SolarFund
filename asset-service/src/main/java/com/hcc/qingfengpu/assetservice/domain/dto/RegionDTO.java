package com.hcc.qingfengpu.assetservice.domain.dto;

import lombok.Data;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
@Data
public class RegionDTO {
    // 地区分页查询
    @Data
    public static class RegionQueryDTO {

        private Long companyId;

        private String keyword;

        private String status;

    }

    // 新增地区
    @Data
    public static class RegionCreateDTO {

        private Long companyId;

        private String status;

        private String name;

    }
    // 修改地区
    @Data
    public static class RegionUpdateDTO {

        private String name;

        private String status;
    }
}