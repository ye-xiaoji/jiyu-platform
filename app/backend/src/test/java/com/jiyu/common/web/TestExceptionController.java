package com.jiyu.common.web;

import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 仅供全局异常处理测试使用的测试控制器。
 */
@RestController
class TestExceptionController {
    @GetMapping("/test/errors/biz")
    ApiResponse<Void> biz() {
        throw new BizException(ErrorCode.VALIDATION_ERROR, "测试业务错误");
    }

    @GetMapping("/test/errors/unexpected")
    ApiResponse<Void> unexpected() {
        throw new IllegalStateException("内部敏感信息");
    }

    @GetMapping("/test/errors/method")
    ApiResponse<Void> method() {
        return ApiResponse.success(null);
    }

    @PostMapping("/test/errors/validation")
    ApiResponse<Void> validation(@Valid @RequestBody TestRequest request) {
        return ApiResponse.success(null);
    }

    record TestRequest(@NotBlank(message = "值不能为空") String value) {
    }
}
