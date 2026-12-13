package com.jiyu.common.security;

import jakarta.servlet.DispatcherType;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.annotation.Order;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * 无状态 JWT 安全链：会话不落服务端、CSRF 关闭（无 Cookie 会话可劫持），令牌校验全部交给前置的 {@link JwtAuthenticationFilter}。
 *
 * <p>授权分两层：URL 级在这里声明公开集合（匿名可浏览的商城/社区读接口、认证流程、API 文档）；其余接口一律要求登录， 细粒度的角色与归属判断由各 Controller 上的
 * {@code @PreAuthorize} 与服务层校验完成——前端守卫同理只管入口，最终裁决在后端。
 *
 * <p>CORS 白名单锁定用户端与管理端的开发端口（5173/5174）；换端口会导致经代理的请求被拒，这是有意配置而非疏漏。
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties({JwtProperties.class, InternalAuthProperties.class})
public class SecurityConfig {
    /**
     * BCrypt 强度 10：单次校验约 100ms 量级，在登录低频场景下安全与耗时平衡。
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    @Order(0)
    SecurityFilterChain actuatorSecurityFilterChain(HttpSecurity http) throws Exception {
        // Actuator 使用独立安全链，避免被业务链的 anyRequest().authenticated() 二次拦截。
        return http.securityMatcher("/actuator/health", "/actuator/health/**", "/actuator/info")
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter,
            RestAuthenticationEntryPoint entryPoint, RestAccessDeniedHandler deniedHandler) throws Exception {
        http.csrf(csrf -> csrf.disable()).cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(
                        // URL 级拒绝由安全链直接响应，方法级拒绝交给全局异常处理器，保证两条路径返回同一契约。
                        exceptions -> exceptions.authenticationEntryPoint(entryPoint)
                                .accessDeniedHandler(deniedHandler))
                .authorizeHttpRequests(auth ->
                        // ASYNC 与 ERROR 分发不带认证信息，放行否则异步/错误派发会被安全链二次拦截。
                        auth.dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                                // 认证流程本身与 API 文档：登录之前没有令牌可用。
                                .requestMatchers("/api/health", "/api/auth/register", "/api/auth/send-verification-code",
                                        "/api/auth/verify-email", "/api/auth/login", "/api/auth/refresh",
                                        "/api/auth/password-reset/**",
                                        "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
                                .permitAll()
                                // 公开商城与社区读接口：匿名可浏览，写操作与个人数据仍要求登录（下方 anyRequest）。
                                .requestMatchers(HttpMethod.GET, "/api/categories", "/api/products", "/api/products/*",
                                        "/api/posts", "/api/posts/*", "/api/articles", "/api/articles/*", "/api/comments",
                                        "/api/media/*")
                                .permitAll()
                                // 内部工具接口：由 InternalToolAuthFilter 做 HMAC 校验，不依赖用户 JWT。
                                .requestMatchers("/internal/v1/tools/**").permitAll()
                                // CORS 预检请求不携带 Authorization，必须放行才能完成协商。
                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll().anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * 内部工具鉴权过滤器独立注册在安全链之前：它只处理 /internal 前缀，不依赖用户 JWT，
     * 也不能用自定义的 {@link JwtAuthenticationFilter} 作为链内锚点（自定义过滤器没有注册顺序）。
     */
    @Bean
    FilterRegistrationBean<InternalToolAuthFilter> internalToolFilterRegistration(InternalToolAuthFilter filter) {
        FilterRegistrationBean<InternalToolAuthFilter> registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/internal/v1/tools/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /**
     * CORS 白名单只开放两个前端开发端口——新增部署域名时在这里显式追加，保持"能连上的来源都可枚举"。
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:5174",
                "http://127.0.0.1:5173", "http://127.0.0.1:5174"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
