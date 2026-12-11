package com.jiyu.common.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 服务健康检查端点；只回答进程是否能正常响应。
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {
    /**
     * 健康检查。
     * <p>
     * 匿名可访问，只返回服务名与固定 UP 状态，不探测数据库、Redis 或模型服务，因此不能用来判断
     * 下游依赖是否可用；部署时的依赖探活应交给各中间件自身的 healthcheck。
     *
     * @return 服务名与状态。
     */
    @GetMapping
    public ApiResponse<HealthResponse> health() {
        return ApiResponse.success(new HealthResponse("jiyu-backend", "UP"));
    }
}
