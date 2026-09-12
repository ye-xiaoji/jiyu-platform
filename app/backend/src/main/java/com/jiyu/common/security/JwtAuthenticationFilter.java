package com.jiyu.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.ApiResponse;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** 解析 Bearer access token，并按 token claim 强制首次改密；全流程不访问数据库。 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private final JwtTokenProvider tokenProvider;
  private final ObjectMapper objectMapper;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String header = request.getHeader("Authorization");
    if (header != null && header.startsWith("Bearer ")) {
      try {
        Claims claims = tokenProvider.parseAccessToken(header.substring(7));
        var authorities =
            java.util.List.of(
                new SimpleGrantedAuthority("ROLE_" + claims.get("role", String.class)));
        var authentication =
            new UsernamePasswordAuthenticationToken(claims.getSubject(), null, authorities);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        if (Boolean.TRUE.equals(claims.get("mustChangePassword", Boolean.class))
            && !isPasswordChangeAllowed(request)) {
          writePasswordChangeRequired(response);
          return;
        }
      } catch (JwtTokenProvider.JwtAuthenticationException exception) {
        // Filter 无法直接写统一响应，将错误码交给后续 EntryPoint 完成 401 JSON 输出。
        request.setAttribute("authErrorCode", exception.errorCode().name());
      }
    }
    chain.doFilter(request, response);
  }

  private boolean isPasswordChangeAllowed(HttpServletRequest request) {
    // refresh 与 logout 必须保留，否则 access token 过期后无法完成强制改密闭环。
    String path = request.getRequestURI();
    String method = request.getMethod();
    return (HttpMethod.POST.matches(method) && "/api/me/password".equals(path))
        || (HttpMethod.GET.matches(method) && "/api/me/profile".equals(path))
        || (HttpMethod.POST.matches(method) && "/api/auth/refresh".equals(path))
        || (HttpMethod.POST.matches(method) && "/api/auth/logout".equals(path));
  }

  private void writePasswordChangeRequired(HttpServletResponse response) throws IOException {
    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
    response.setContentType("application/json");
    response.setCharacterEncoding("UTF-8");
    response
        .getWriter()
        .write(
            objectMapper.writeValueAsString(
                ApiResponse.error(
                    ErrorCode.PASSWORD_CHANGE_REQUIRED.name(),
                    ErrorCode.PASSWORD_CHANGE_REQUIRED.getDefaultMessage())));
  }
}
