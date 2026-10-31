package com.jiyu.common.security;

import com.jiyu.common.error.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * 负责签发和解析 RS256 access JWT。
 *
 * <p>生产环境只从外部配置读取 PEM 公私钥；dev/test 在未提供密钥时生成进程内临时密钥对，避免测试密钥进入仓库。
 */
@Component
public class JwtTokenProvider {
    static final String DEFAULT_ISSUER = "jiyu-backend";
    static final String DEFAULT_AUDIENCE = "jiyu-api";
    static final String DEFAULT_KEY_ID = "jiyu-rs256-1";

    private final JwtProperties properties;
    private final RSAPrivateKey privateKey;
    private final RSAPublicKey publicKey;

    public JwtTokenProvider(JwtProperties properties, Environment environment) {
        if (properties == null) {
            throw new IllegalStateException("JWT 配置不能为空");
        }
        this.properties = withMetadataDefaults(properties);
        if (this.properties.accessTtl() == null || this.properties.accessTtl().isZero()
                || this.properties.accessTtl().isNegative() || this.properties.refreshTtl() == null
                || this.properties.refreshTtl().isZero() || this.properties.refreshTtl().isNegative())
            throw new IllegalStateException("JWT access/refresh TTL 必须配置为正值");
        boolean missingPrivateKey = blank(this.properties.privateKey());
        boolean missingPublicKey = blank(this.properties.publicKey());
        if (missingPrivateKey || missingPublicKey) {
            if (missingPrivateKey && missingPublicKey && isEphemeralKeyProfile(environment)) {
                KeyPair pair = generateEphemeralKeyPair();
                this.privateKey = (RSAPrivateKey) pair.getPrivate();
                this.publicKey = (RSAPublicKey) pair.getPublic();
                return;
            }
            throw new IllegalStateException(
                    "当前运行环境必须配置 JWT_PRIVATE_KEY 和 JWT_PUBLIC_KEY；JWT_SECRET（旧 HS256 配置）不能用于 RS256");
        }
        this.privateKey = readPrivateKey(this.properties.privateKey());
        this.publicKey = readPublicKey(this.properties.publicKey());
    }

    private static JwtProperties withMetadataDefaults(JwtProperties source) {
        return new JwtProperties(source.privateKey(), source.publicKey(),
                valueOrDefault(source.issuer(), DEFAULT_ISSUER), valueOrDefault(source.audience(), DEFAULT_AUDIENCE),
                valueOrDefault(source.keyId(), DEFAULT_KEY_ID), source.accessTtl(), source.refreshTtl());
    }

    private static String valueOrDefault(String value, String defaultValue) {
        return blank(value) ? defaultValue : value.trim();
    }

    private static boolean isEphemeralKeyProfile(Environment environment) {
        return environment != null && environment.acceptsProfiles(Profiles.of("dev", "test"));
    }

    private static KeyPair generateEphemeralKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception exception) {
            throw new IllegalStateException("无法生成开发环境临时 RSA 密钥", exception);
        }
    }

    public String createAccessToken(Long userId, String role) {
        return createAccessToken(userId, role, false);
    }

    public String createAccessToken(Long userId, String role, boolean mustChangePassword) {
        return createAccessToken(userId, role, mustChangePassword, Instant.now(), properties.accessTtl());
    }

    /**
     * 支持指定签发时间和有效期，便于验证过期令牌路径；业务调用仍使用默认有效期重载。
     */
    public String createAccessToken(Long userId, String role, boolean mustChangePassword, Instant issuedAt,
            Duration ttl) {
        return Jwts.builder().header().keyId(properties.keyId()).and().issuer(properties.issuer())
                .audience().add(properties.audience()).and().subject(userId.toString()).claim("role", role)
                .claim("type", "access").claim("mustChangePassword", mustChangePassword)
                .issuedAt(Date.from(issuedAt)).expiration(Date.from(issuedAt.plus(ttl)))
                .signWith(privateKey, SignatureAlgorithm.RS256).compact();
    }

    public Claims parseAccessToken(String token) {
        try {
            Jws<Claims> parsed = Jwts.parser().verifyWith(publicKey).requireIssuer(properties.issuer())
                    .requireAudience(properties.audience()).build().parseSignedClaims(token);
            if (!SignatureAlgorithm.RS256.getValue().equals(parsed.getHeader().getAlgorithm()))
                throw new JwtAuthenticationException(ErrorCode.TOKEN_INVALID);
            if (!properties.keyId().equals(parsed.getHeader().getKeyId()))
                throw new JwtAuthenticationException(ErrorCode.TOKEN_INVALID);
            Claims claims = parsed.getPayload();
            if (!"access".equals(claims.get("type", String.class)))
                throw new JwtAuthenticationException(ErrorCode.TOKEN_INVALID);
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

    private static RSAPrivateKey readPrivateKey(String pem) {
        try {
            byte[] bytes = decodePem(pem, "PRIVATE KEY");
            PrivateKey key = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(bytes));
            return (RSAPrivateKey) key;
        } catch (InvalidKeySpecException | java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("JWT 私钥不是有效的 PKCS#8 RSA PEM", exception);
        }
    }

    private static RSAPublicKey readPublicKey(String pem) {
        try {
            byte[] bytes = decodePem(pem, "PUBLIC KEY");
            PublicKey key = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(bytes));
            return (RSAPublicKey) key;
        } catch (InvalidKeySpecException | java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("JWT 公钥不是有效的 X.509 RSA PEM", exception);
        }
    }

    private static byte[] decodePem(String pem, String type) {
        String normalized = pem.replace("\\n", "\n").replace("-----BEGIN " + type + "-----", "")
                .replace("-----END " + type + "-----", "").replaceAll("\\s", "");
        try {
            return Base64.getDecoder().decode(normalized.getBytes(StandardCharsets.US_ASCII));
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("JWT PEM 编码无效", exception);
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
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
