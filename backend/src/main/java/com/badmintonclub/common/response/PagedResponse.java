package com.badmintonclub.common.response;
import org.springframework.data.domain.Page;

import java.util.List;

public class PagedResponse<T> {
    private List<T> data;
    private PageMeta meta;

    public PagedResponse(List<T> data, PageMeta meta) {
        this.data = data;
        this.meta = meta;
    }

    public static <T> PagedResponse<T> from(Page<T> page) {
        PageMeta meta = new PageMeta(
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext(),
                page.hasPrevious()
        );
        return new PagedResponse<>(page.getContent(), meta);
    }

    public List<T> getData() { return data; }
    public PageMeta getMeta() { return meta; }
}