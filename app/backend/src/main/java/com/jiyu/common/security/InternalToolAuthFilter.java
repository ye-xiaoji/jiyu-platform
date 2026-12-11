package com.jiyu.common.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 内部工具接口的 HMAC 鉴权过滤器，只作用于 {@code /internal/v1/tools/**}。
 *
 * <p>待签串为 {@code timestamp\nMETHOD\npath\nsha256(body)}，与 AI 服务的内部鉴权算法对称、共享同一密钥。
 * 任一头缺失或格式不符一律 401——密钥未配置时同样拒绝，不做匿名降级。
 *
 * <p>请求体里出现 {@code userId}/{@code user_id} 一律 400：用户身份只能来自签名上下文，
 * 避免调用方自带身份绕过按用户过滤。
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InternalToolAuthFilter extends OncePerRequestFilter {
    private static final String PREFIX = "/internal/v1/tools";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final long MAX_CLOCK_SKEW_SECONDS = 300;
    private static final int MAX_BODY_BYTES = 64 * 1024;
    private static final Pattern TIMESTAMP = Pattern.compile("[0-9]{1,12}");
    private static final Pattern SIGNATURE = Pattern.compile("[0-9a-f]{64}");
    private static final Pattern USER_ID = Pattern.compile("[0-9]{1,19}");
    private static final Pattern TRACE_ID = Pattern.compile("[A-Za-z0-9._:-]{1,64}");

    private final InternalAuthProperties properties;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String secret = properties.getSecret();
        if (secret == null || secret.isBlank()) {
            log.warn("内部工具接口未配置共享密钥，拒绝请求：path={}", request.getRequestURI());
            reject(response, HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            rejectBadRequest(response, "Request body too large");
            return;
        }

        String timestamp = request.getHeader("X-Internal-Timestamp");
        String signature = request.getHeader("X-Internal-Signature");
        String userId = request.getHeader("X-User-Id");
        String traceId = request.getHeader("X-Trace-Id");
        if (!validHeaders(timestamp, signature, userId, traceId)
                || Math.abs(Instant.now().getEpochSecond() - Long.parseLong(timestamp)) > MAX_CLOCK_SKEW_SECONDS) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        // 签名覆盖原始路径（不含 query），与调用方的 request.url.path 对齐。
        String payload = timestamp + "\n" + request.getMethod().toUpperCase(Locale.ROOT) + "\n"
                + request.getRequestURI() + "\n" + sha256Hex(body);
        if (!signatureMatches(secret, payload, signature)) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        if (declaresUserId(body, request.getContentType())) {
            rejectBadRequest(response, "User identity must come from the signed context");
            return;
        }

        chain.doFilter(new CachedBodyRequest(request, body), response);
    }

    private boolean validHeaders(String timestamp, String signature, String userId, String traceId) {
        return timestamp != null && TIMESTAMP.matcher(timestamp).matches()
                && signature != null && SIGNATURE.matcher(signature).matches()
                && userId != null && USER_ID.matcher(userId).matches()
                && traceId != null && TRACE_ID.matcher(traceId).matches();
    }

    private boolean signatureMatches(String secret, String payload, String signature) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            String expected = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            // 算法不可用属于运行环境故障，按鉴权失败处理并保留堆栈，避免静默放行。
            log.warn("内部工具签名计算失败", exception);
            return false;
        }
    }

    private boolean declaresUserId(byte[] body, String contentType) {
        if (body.length == 0 || contentType == null
                || !contentType.toLowerCase(Locale.ROOT).contains("json"))
            return false;
        try {
            JsonNode node = objectMapper.readTree(body);
            return node != null && node.isObject() && (node.has("userId") || node.has("user_id"));
        } catch (IOException exception) {
            // 非法 JSON 交给后续消息转换器返回 400，这里不额外判定。
            return false;
        }
    }

    private static String sha256Hex(byte[] body) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private void reject(HttpServletResponse response, int status) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter()
                .write("{\"code\":\"INTERNAL_AUTH_FAILED\",\"message\":\"Internal authentication failed\"}");
    }

    private void rejectBadRequest(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":\"INVALID_REQUEST\",\"message\":\"" + message + "\"}");
    }

    /** 让后续过滤器与 Controller 仍能读到请求体。 */
    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream buffer = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return buffer.read();
                }

                @Override
                public int read(byte[] bytes, int offset, int length) {
                    return buffer.read(bytes, offset, length);
                }

                @Override
                public boolean isFinished() {
                    return buffer.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException("Async body read is not supported");
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
