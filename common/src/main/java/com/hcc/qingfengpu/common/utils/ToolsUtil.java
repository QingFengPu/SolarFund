package com.hcc.qingfengpu.common.utils;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hcc.qingfengpu.common.dto.PageDTO;

import java.util.UUID;

public class ToolsUtil {
    /**
     * 生成带前缀的编号
     */
    public static String generateCode(String prefix) {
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

    public static <T> Page<T> buildPage(PageDTO pageDTO) {
        int page = pageDTO.getPage() == null || pageDTO.getPage() < 1 ? 1 : pageDTO.getPage();
        int size = pageDTO.getSize() == null || pageDTO.getSize() < 1 ? 10 : pageDTO.getSize();
        return new Page<>(page, size);
    }
}
