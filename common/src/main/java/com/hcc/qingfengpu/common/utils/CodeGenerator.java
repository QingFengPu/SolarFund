package com.hcc.qingfengpu.common.utils;

import java.util.UUID;

public class CodeGenerator {
    private CodeGenerator() {
    }
    /**
     * 生成带前缀的编号
     */
    public static String generate(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            throw new IllegalArgumentException("编号前缀不能为空");
        }

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8)
                .toUpperCase();
        return prefix + "_" + suffix;
    }
}
