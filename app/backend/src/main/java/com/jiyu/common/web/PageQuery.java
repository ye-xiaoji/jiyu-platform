package com.jiyu.common.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 通用分页请求参数。
 */
public record PageQuery(@Min(1) Integer page, @Min(1) @Max(50) Integer size) {
    public PageQuery {
        page = page == null ? 1 : page;
        size = size == null ? 12 : size;
    }
}
