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
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 解析 Bearer access token 并写入 Spring Security 上下文；全流程<b>不访问数据库</b>——角色、改密标记等全部来自签发时写入的
 * claim，单个请求零额外查询，代价是状态变化（禁用、改密）要到令牌过期或重新登录才生效。
 *
 * <p>额外承担强制改密的网关拦截：claim 标记为真时只放行白名单端点（见 {@link #isPasswordChangeAllowed}），保证用户能完成"改密 →
 * 重新登录"闭环而被挡在其余业务之外。
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider tokenProvider;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = tokenProvider.parseAccessToken(header.substring(7));
                // 角色（ROLE_ADMIN / ROLE_USER）来自签发时写入的 claim，供方法级 @PreAuthorize 使用。
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + claims.get("role", String.class)));
                var authentication = new UsernamePasswordAuthenticationToken(claims.getSubject(), null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                // 改密拦截发生在认证成功之后：未登录请求由 EntryPoint 走 401，已登录但未改密走 403。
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
        response.getWriter()
                .write(objectMapper.writeValueAsString(ApiResponse.error(ErrorCode.PASSWORD_CHANGE_REQUIRED.name(),
                        ErrorCode.PASSWORD_CHANGE_REQUIRED.getDefaultMessage())));
    }
}
