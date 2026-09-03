package com.jiyu.common.web;

/**
 * 健康检查接口返回的数据。
 */
public record HealthResponse(String service, String status) {
}
