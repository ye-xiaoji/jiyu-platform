package com.jiyu.common.web;

import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.error.RequestValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 统一处理接口层异常，实现"HTTP 状态 + 业务码"的双轨约定：
 *
 * <ul>
 *   <li><b>业务失败</b>（BizException）：HTTP 200 + 业务码——调用方按 code 分支，这类失败是业务流程的一部分（库存不足、状态不对等）；
 *   <li><b>框架层异常</b>（鉴权、权限、参数、404 等）：映射到对应 4xx/5xx 状态码，同时响应体仍用统一信封，前端解析方式不变；
 *   <li><b>未预期异常</b>：500，完整记录服务端日志但<b>响应不泄漏异常消息与堆栈</b>，避免把内部实现暴露给调用方。
 * </ul>
 *
 * <p>例外：AI_SESSION_NOT_FOUND 映射 404——前端依赖它区分"会话不存在需要新建"与普通业务失败。
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBizException(BizException exception) {
        HttpStatus status = exception.getErrorCode() == ErrorCode.AI_SESSION_NOT_FOUND ? HttpStatus.NOT_FOUND
                : HttpStatus.OK;
        return ResponseEntity.status(status)
                .body(ApiResponse.error(exception.getErrorCode().name(), exception.getMessage()));
    }

    @ExceptionHandler(RequestValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleRequestValidation(RequestValidationException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ErrorCode.VALIDATION_ERROR.name(), exception.getMessage()));
    }

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthorizationDeniedException(Exception exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(ErrorCode.FORBIDDEN.name(), ErrorCode.FORBIDDEN.getDefaultMessage()));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException exception) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(ApiResponse
                .error(ErrorCode.METHOD_NOT_ALLOWED.name(), ErrorCode.METHOD_NOT_ALLOWED.getDefaultMessage()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ErrorCode.NOT_FOUND.name(), ErrorCode.NOT_FOUND.getDefaultMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException exception) {
        // multipart 上限在进入业务代码前由 Servlet 容器抛出，必须在这里翻译成业务码，前端才能展示可读提示。
        return ResponseEntity.ok().body(
                ApiResponse.error(ErrorCode.MEDIA_TOO_LARGE.name(), ErrorCode.MEDIA_TOO_LARGE.getDefaultMessage()));
    }

    @ExceptionHandler({ MethodArgumentNotValidException.class, BindException.class, ConstraintViolationException.class,
            HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class })
    public ResponseEntity<ApiResponse<Void>> handleValidationException(Exception exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ErrorCode.VALIDATION_ERROR.name(), validationMessage(exception)));
    }

    private String validationMessage(Exception exception) {
        if (exception instanceof BindException bindException) {
            FieldError fieldError = bindException.getFieldError();
            if (fieldError != null && fieldError.getDefaultMessage() != null) {
                return fieldError.getDefaultMessage();
            }
        }
        if (exception instanceof ConstraintViolationException violationException) {
            return violationException.getConstraintViolations().stream().map(ConstraintViolation::getMessage)
                    .filter(message -> message != null && !message.isBlank()).findFirst()
                    .orElse(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }
        if (exception instanceof HandlerMethodValidationException methodValidationException) {
            return methodValidationException.getAllErrors().stream().map(error -> error.getDefaultMessage())
                    .filter(message -> message != null && !message.isBlank()).findFirst()
                    .orElse(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }
        if (exception instanceof MethodArgumentTypeMismatchException typeMismatchException) {
            return "参数 " + typeMismatchException.getName() + " 类型不正确";
        }
        return ErrorCode.VALIDATION_ERROR.getDefaultMessage();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception exception) {
        log.error("未预期的接口异常", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(ErrorCode.INTERNAL_ERROR.name(), ErrorCode.INTERNAL_ERROR.getDefaultMessage()));
    }
}
