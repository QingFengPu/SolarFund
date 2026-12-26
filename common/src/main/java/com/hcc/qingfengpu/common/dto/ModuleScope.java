package com.hcc.qingfengpu.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.io.Serializable;

/**
 * 模块访问范围
 *
 * @param moduleCode 模块编码（如 M01-M13）
 * @param scopeType  范围类型（PLATFORM / COMPANY_PREFIX / REGION / STATION）
 * @param scopeId    范围编号（PLATFORM 时为 null，其他类型为对应的 ID）
 */
public record ModuleScope(
        String moduleCode,
        String scopeType,
        Long scopeId
) implements Serializable {


    /**
     * 判断是否为公司级范围
     */
    //Jackson 默认会将符合 JavaBean 命名规则的 isXxx() 方法识别为 JSON 属性，因此序列化时输出了
    @JsonIgnore
    public boolean isCompany() {
        return "COMPANY_PREFIX".equals(scopeType);
    }

    /**
     * 判断是否为地区级范围
     */
    @JsonIgnore
    public boolean isRegion() {
        return "REGION".equals(scopeType);
    }

    /**
     * 判断是否为电站级范围
     */
    @JsonIgnore
    public boolean isStation() {
        return "STATION".equals(scopeType);
    }


    /**
     * 从字符串反序列化
     *
     * @param scopeStr 格式：M04:REGION:10 或 M01:PLATFORM
     * @return ModuleScope 对象
     * @throws IllegalArgumentException 格式错误时抛出
     */
    public static ModuleScope fromString(String scopeStr) {
        if (scopeStr == null || scopeStr.isBlank()) {
            throw new IllegalArgumentException("ModuleConstants scope string cannot be null or blank");
        }

        String[] parts = scopeStr.split(":");

        if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid module scope format: " + scopeStr);
        }

        String moduleCode = parts[0].trim();
        String scopeType = parts[1].trim();
        Long scopeId = parts.length > 2 ? Long.parseLong(parts[2].trim()) : null;

        return new ModuleScope(moduleCode, scopeType, scopeId);
    }
}
