package com.jiyu.common.error;

/**
 * 系统级错误码。
 *
 * <p>业务错误码由对应业务模块按需扩充，不在公共枚举中一次性穷举。
 */
public enum ErrorCode {
  INTERNAL_ERROR("系统内部错误"),
  VALIDATION_ERROR("参数校验失败");

  private final String defaultMessage;

  ErrorCode(String defaultMessage) {
    this.defaultMessage = defaultMessage;
  }

  public String getDefaultMessage() {
    return defaultMessage;
  }
}
