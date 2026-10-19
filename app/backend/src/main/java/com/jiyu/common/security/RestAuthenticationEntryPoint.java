package com.jiyu.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * 统一输出 401 JSON。
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        // 该属性由 JWT Filter 写入，二者共享错误码才能区分过期、伪造与缺少凭证。
        String code = (String) request.getAttribute("authErrorCode");
        ErrorCode errorCode = code == null ? ErrorCode.AUTH_REQUIRED : ErrorCode.valueOf(code);
        response.getWriter().write(
                objectMapper.writeValueAsString(ApiResponse.error(errorCode.name(), errorCode.getDefaultMessage())));
    }
}
