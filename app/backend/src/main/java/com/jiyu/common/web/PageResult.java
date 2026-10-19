package com.jiyu.common.web;

import java.util.List;

/**
 * 通用分页响应结果。
 */
public record PageResult<T>(List<T> items, long page, long size, long total) {
}
