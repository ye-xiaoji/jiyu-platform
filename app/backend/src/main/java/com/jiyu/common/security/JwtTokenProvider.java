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

/** 负责签发和解析无状态 access JWT。 */
@Component
public class JwtTokenProvider {
  private final JwtProperties properties;
  private final SecretKey key;

  public JwtTokenProvider(JwtProperties properties) {
    this.properties = properties;
    this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
  }

  public String createAccessToken(Long userId, String role) {
    return createAccessToken(userId, role, false);
  }

  /** 签发带首次改密标记的 access token；标记来自用户状态，不在 token 外另查数据库。 */
  public String createAccessToken(Long userId, String role, boolean mustChangePassword) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(userId.toString())
        .claim("role", role)
        .claim("type", "access")
        .claim("mustChangePassword", mustChangePassword)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(properties.accessTtl())))
        .signWith(key)
        .compact();
  }

  public Claims parseAccessToken(String token) {
    try {
      Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
      if (!"access".equals(claims.get("type", String.class))) {
        throw new JwtAuthenticationException(ErrorCode.TOKEN_INVALID);
      }
      return claims;
    } catch (ExpiredJwtException exception) {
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
