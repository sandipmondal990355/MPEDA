package com.mpeda.app.utils;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public class PageUtils {

    private static final int MAX_SIZE = 100;

    private PageUtils() {}

    public static Pageable cap(Pageable pageable) {
        return PageRequest.of(
                pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), MAX_SIZE),
                pageable.getSort());
    }
}