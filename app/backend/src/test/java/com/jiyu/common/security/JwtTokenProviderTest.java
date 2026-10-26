package com.jiyu.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jiyu.common.error.ErrorCode;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtTokenProviderTest {
    private static final String ISSUER = "jiyu-test";
    private static final String AUDIENCE = "jiyu-test-api";
    private static final String KEY_ID = "test-kid";
    private KeyPair keyPair;
    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        JwtProperties properties = new JwtProperties(pem("PRIVATE KEY", keyPair.getPrivate().getEncoded()),
                pem("PUBLIC KEY", keyPair.getPublic().getEncoded()), ISSUER, AUDIENCE, KEY_ID,
                Duration.ofMinutes(30), Duration.ofDays(7));
        provider = new JwtTokenProvider(properties, null);
    }

    @Test
    void validTokenRequiresRs256AndConfiguredClaims() {
        String token = token(ISSUER, AUDIENCE, KEY_ID, SignatureAlgorithm.RS256);
        assertThat(provider.parseAccessToken(token).getSubject()).isEqualTo("42");
    }

    @Test
    void wrongIssuerAudienceAndKeyIdAreRejected() {
        assertInvalid(token("other", AUDIENCE, KEY_ID, SignatureAlgorithm.RS256));
        assertInvalid(token(ISSUER, "other", KEY_ID, SignatureAlgorithm.RS256));
        assertInvalid(token(ISSUER, AUDIENCE, "other", SignatureAlgorithm.RS256));
    }

    @Test
    void wrongAlgorithmIsRejectedEvenWithAValidRsaSignature() {
        assertInvalid(token(ISSUER, AUDIENCE, KEY_ID, SignatureAlgorithm.RS384));
    }

    private String token(String issuer, String audience, String keyId, SignatureAlgorithm algorithm) {
        Instant now = Instant.now();
        return Jwts.builder().header().keyId(keyId).and().issuer(issuer).audience().add(audience).and()
                .subject("42").claim("type", "access").claim("role", "USER")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(120)))
                .signWith(keyPair.getPrivate(), algorithm).compact();
    }

    private void assertInvalid(String token) {
        assertThatThrownBy(() -> provider.parseAccessToken(token))
                .isInstanceOf(JwtTokenProvider.JwtAuthenticationException.class)
                .extracting(exception -> ((JwtTokenProvider.JwtAuthenticationException) exception).errorCode())
                .isEqualTo(ErrorCode.TOKEN_INVALID);
    }

    private static String pem(String type, byte[] bytes) {
        return "-----BEGIN " + type + "-----\n" + Base64.getEncoder().encodeToString(bytes)
                + "\n-----END " + type + "-----";
    }
}
