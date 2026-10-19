package com.jiyu.common.web;

import java.time.Instant;

/**
 * 后端统一 API 响应包装。
 *
 * <p>约定：<b>业务失败也返回 HTTP 200</b>，由 {@code code} 表达业务结果——前端只需按 code 分支，不必同时解析 HTTP 状态与响应体； 4xx/5xx
 * 仅保留给鉴权、权限、参数格式等框架层异常（见 GlobalExceptionHandler 的双轨约定）。
 *
 * @param code 响应编码，成功响应使用 {@code OK}；业务失败为 ErrorCode 枚举语义串
 * @param message 面向调用方的响应说明（可直接展示给用户）
 * @param data 响应数据；失败时为 null
 * @param timestamp 响应创建时间，用于排障时与日志对账
 */
public record ApiResponse<T>(String code, String message, T data, Instant timestamp) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>("OK", "success", data, Instant.now());
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        return new ApiResponse<>(code, message, null, Instant.now());
    }
}
