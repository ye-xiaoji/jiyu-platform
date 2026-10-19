package com.jiyu.common.security;

import com.jiyu.common.error.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/**
 * 负责签发和解析无状态 access JWT。
 *
 * <p>职责边界：只管 access 令牌本身；refresh 令牌的生成、轮换与吊销由认证域在 Redis 层完成，两者不共享状态。
 * 解析侧把"过期"与"无效"拆成两个错误码——前端据此决定走静默刷新还是跳登录页。
 */
@Component
public class JwtTokenProvider {
    private final JwtProperties properties;
    private final SecretKey key;

    /**
     * 手写构造器：SecretKey 需要从配置密钥一次性派生，无法用字段注入表达。
     */
    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(Long userId, String role) {
        return createAccessToken(userId, role, false);
    }

    /**
     * 签发带首次改密标记的 access token；标记来自用户状态，不在 token 外另查数据库。
     */
    public String createAccessToken(Long userId, String role, boolean mustChangePassword) {
        Instant now = Instant.now();
        return Jwts.builder().subject(userId.toString()).claim("role", role).claim("type", "access")
                .claim("mustChangePassword", mustChangePassword).issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.accessTtl()))).signWith(key).compact();
    }

    public Claims parseAccessToken(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            // type claim 防止 refresh 令牌被冒充 access 使用——两类令牌密钥相同，仅靠类型区分。
            if (!"access".equals(claims.get("type", String.class))) {
                throw new JwtAuthenticationException(ErrorCode.TOKEN_INVALID);
            }
            return claims;
        } catch (ExpiredJwtException exception) {
            // 过期单独成码：前端 api-client 据此走静默刷新，其余无效令牌直接跳登录。
            throw new JwtAuthenticationException(ErrorCode.TOKEN_EXPIRED, exception);
        } catch (JwtAuthenticationException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new JwtAuthenticationException(ErrorCode.TOKEN_INVALID, exception);
        }
    }

    public Duration accessTtl() {
        return properties.accessTtl();
    }

    public static class JwtAuthenticationException extends RuntimeException {
        private final ErrorCode errorCode;

        public JwtAuthenticationException(ErrorCode errorCode, Throwable cause) {
            super(errorCode.name(), cause);
            this.errorCode = errorCode;
        }

        public JwtAuthenticationException(ErrorCode errorCode) {
            this(errorCode, null);
        }

        public ErrorCode errorCode() {
            return errorCode;
        }
    }
}
