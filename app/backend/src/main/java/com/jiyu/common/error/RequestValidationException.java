package com.jiyu.common.error;

/**
 * 请求结构不满足业务前置条件时使用的 HTTP 400 异常。
 */
public class RequestValidationException extends RuntimeException {
    public RequestValidationException(String message) {
        super(message);
    }
}
