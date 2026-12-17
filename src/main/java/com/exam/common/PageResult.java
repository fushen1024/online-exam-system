package com.exam.common;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 统一分页结构。请求参数：page（从 1 开始，默认 1）、size（默认 10，最大 100）。
 */
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    private List<T> list = Collections.emptyList();
    private long total;
    private int page;
    private int size;

    public PageResult() {
    }

    public PageResult(List<T> list, long total, int page, int size) {
        this.list = list == null ? Collections.emptyList() : list;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public static <T> PageResult<T> of(List<T> list, long total, int page, int size) {
        return new PageResult<>(list, total, page, size);
    }

    public static <T> PageResult<T> empty(int page, int size) {
        return new PageResult<>(Collections.emptyList(), 0, page, size);
    }

    /** 规范化页码，非法值回落到 1 */
    public static int normalizePage(Integer page) {
        if (page == null || page < 1) {
            return 1;
        }
        return page;
    }

    /** 规范化每页条数，默认 10，最大 100 */
    public static int normalizeSize(Integer size) {
        if (size == null || size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    /** MyBatis 用的偏移量 */
    public static int offset(int page, int size) {
        return (page - 1) * size;
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public int getTotalPages() {
        return size <= 0 ? 0 : (int) Math.ceil(total * 1.0 / size);
    }
}
