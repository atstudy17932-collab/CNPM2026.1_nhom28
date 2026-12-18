package com.bluemoon.apartment.dto;

import java.util.List;

/** Kết quả phân trang đơn giản (tối đa 10 bản ghi / trang). */
public record PageResult<T>(List<T> items, int page, int totalPages, int totalItems, int pageSize) {
    public static final int DEFAULT_PAGE_SIZE = 10;

    public static <T> PageResult<T> of(List<T> all, int requestedPage, int pageSize) {
        int size = pageSize <= 0 ? DEFAULT_PAGE_SIZE : pageSize;
        int total = all == null ? 0 : all.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / size));
        int current = Math.max(1, Math.min(requestedPage, totalPages));
        if (total == 0) {
            return new PageResult<>(List.of(), 1, 1, 0, size);
        }
        int from = (current - 1) * size;
        int to = Math.min(from + size, total);
        return new PageResult<>(all.subList(from, to), current, totalPages, total, size);
    }

    public boolean hasPrev() {
        return page > 1;
    }

    public boolean hasNext() {
        return page < totalPages;
    }
}
