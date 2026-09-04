package com.jiyu.common.web;

import java.time.Instant;

/**
 * 后端统一 API 响应包装。
 *
 * @param code 响应编码，成功响应使用 {@code OK}
 * @param message 面向调用方的响应说明
 * @param data 响应数据
 * @param timestamp 响应创建时间
 */
public record ApiResponse<T>(String code, String message, T data, Instant timestamp) {
  public static <T> ApiResponse<T> success(T data) {
    return new ApiResponse<>("OK", "success", data, Instant.now());
  }

  public static <T> ApiResponse<T> error(String code, String message) {
    return new ApiResponse<>(code, message, null, Instant.now());
  }
}
