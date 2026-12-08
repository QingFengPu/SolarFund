package com.hcc.qingfengpu.common.result;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
@Data
public class PageResult<T> {
    private Integer pageNum;
    //每页数量
    private Integer pageSize;
    //总数量
    private Long total;
    //总页数
    private Integer totalPages;
    //数据列表
    private List<T> list;

    private final long timestamp;

    // 无参构造函数
    public PageResult() {
        this.timestamp = System.currentTimeMillis();
    }
    // 全参构造函数
    public PageResult(Integer pageNum, Integer pageSize, Long total, Integer totalPages, List<T> list) {
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.total = total;
        this.totalPages = totalPages;
        this.list = list;
        this.timestamp = System.currentTimeMillis();
    }
    // 快速构建空分页结果
    public static <T> PageResult<T> empty() {
        return new PageResult<>(null, null, 0L, 0, new ArrayList<>());
    }

    // 快速构建带数据的分页结果
    public static <T> PageResult<T> build(Integer pageNum, Integer pageSize, Long total, Integer totalPages, List<T> list) {
        PageResult<T> result = new PageResult<>();
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        result.setTotal(total);
        result.setTotalPages(totalPages);
        result.setList(list != null ? list : new ArrayList<>());
        return result;
    }

    // 快速构建成功结果，传入数据列表和分页参数
    public static <T> PageResult<T> success(List<T> list, int pageNum, int pageSize, long total) {
        PageResult<T> result = new PageResult<>();
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        result.setTotal(total);

        // 计算总页数
        int totalPages = (int) Math.ceil((double) total / pageSize);
        result.setTotalPages(totalPages);
        result.setList(list != null ? list : new ArrayList<>());
        return result;
    }

}
