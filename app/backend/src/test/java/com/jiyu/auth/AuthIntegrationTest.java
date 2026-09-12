package com.jiyu.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.AbstractIntegrationTest;
import com.jiyu.auth.domain.CodePurpose;
import com.jiyu.auth.infrastructure.storage.InMemoryVerificationCodeStore;
import com.jiyu.user.domain.UserRole;
import com.jiyu.user.domain.UserStatus;
import com.jiyu.user.infrastructure.persistence.UserDO;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** 登录鉴权错误矩阵与贯通链路集成测试。 */
@AutoConfigureMockMvc
@Import(TestAdminController.class)
class AuthIntegrationTest extends AbstractIntegrationTest {
  private static final String PASSWORD = "Passw0rd123";
  private static final String TEST_SECRET =
      "test-only-jwt-secret-key-0123456789abcdefghijklmnopqrstuvwxyz";

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private InMemoryVerificationCodeStore codeStore;
  @Autowired private UserMapper userMapper;
  @Autowired private PasswordEncoder passwordEncoder;

  @Test
  void registerDuplicateUsernameEmailAndInvalidInputShouldReturnExpectedCodes() throws Exception {
    String suffix = Long.toString(System.nanoTime());
    String email = "duplicate-" + suffix + "@example.com";
    String username = userName("dup", suffix);
    register(email, username).andExpect(status().isOk());
    register("other-" + suffix + "@example.com", username)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
    register(email.toUpperCase(), userName("other", suffix))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"bad\",\"username\":\"x\",\"password\":\"short\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void verificationCodeWrongCodeAndResendCooldownShouldReturnExpectedCodes() throws Exception {
    String suffix = Long.toString(System.nanoTime());
    String email = "code-" + suffix + "@example.com";
    register(email, userName("code", suffix)).andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"code\":\"000000\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("VERIFICATION_CODE_INVALID"));
    mockMvc
        .perform(
            post("/api/auth/send-verification-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("RESEND_TOO_FREQUENT"));
  }

  @Test
  void loginFailureMatrixShouldReturnExpectedBusinessCodes() throws Exception {
    String suffix = Long.toString(System.nanoTime());
    String email = "login-" + suffix + "@example.com";
    String username = userName("login", suffix);
    registerAndVerify(email, username);
    login(email, PASSWORD).andExpect(jsonPath("$.code").value("OK"));
    login(email.toUpperCase(), PASSWORD).andExpect(jsonPath("$.code").value("OK"));
    JsonNode usernameLogin =
        data(
            login(username.toUpperCase(), PASSWORD)
                .andExpect(jsonPath("$.code").value("OK"))
                .andReturn());
    mockMvc
        .perform(get("/api/auth/me").with(bearer(usernameLogin.get("accessToken").asText())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.username").value(username))
        .andExpect(jsonPath("$.data.mustChangePassword").value(false));
    login(username, "WrongPass123").andExpect(jsonPath("$.code").value("CREDENTIALS_INVALID"));
    String pendingEmail = "pending-" + suffix + "@example.com";
    String pendingUsername = userName("pending", suffix);
    register(pendingEmail, pendingUsername).andExpect(status().isOk());
    login(pendingUsername, PASSWORD).andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
    UserDO user = userMapper.selectForAuthByUsername(username);
    user.setStatus(UserStatus.DISABLED);
    userMapper.updateById(user);
    login(username, PASSWORD).andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    user.setStatus(UserStatus.DELETED);
    userMapper.updateById(user);
    login(username, PASSWORD).andExpect(jsonPath("$.code").value("CREDENTIALS_INVALID"));
  }

  @Test
  void firstLoginPasswordChangeClaimBlocksBusinessUntilNewLogin() throws Exception {
    String suffix = Long.toString(System.nanoTime());
    String username = userName("first-admin", suffix);
    UserDO admin = new UserDO();
    admin.setUsername(username);
    admin.setEmail("first-admin-" + suffix + "@example.com");
    admin.setPasswordHash(passwordEncoder.encode(PASSWORD));
    admin.setNickname(username);
    admin.setRole(UserRole.ADMIN);
    admin.setStatus(UserStatus.NORMAL);
    admin.setEmailVerified(true);
    admin.setMustChangePassword(true);
    userMapper.insert(admin);

    JsonNode firstLogin =
        data(
            login(username, PASSWORD)
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.user.mustChangePassword").value(true))
                .andReturn());
    String firstAccess = firstLogin.get("accessToken").asText();
    String firstRefresh = firstLogin.get("refreshToken").asText();
    mockMvc
        .perform(get("/api/admin/overview").with(bearer(firstAccess)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    mockMvc
        .perform(get("/api/me/posts").with(bearer(firstAccess)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    mockMvc.perform(get("/api/me/profile").with(bearer(firstAccess))).andExpect(status().isOk());

    JsonNode rotated =
        data(refresh(firstRefresh).andExpect(jsonPath("$.code").value("OK")).andReturn());
    mockMvc
        .perform(
            post("/api/auth/logout")
                .with(bearer(rotated.get("accessToken").asText()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + rotated.get("refreshToken").asText() + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"));

    JsonNode secondLogin =
        data(login(username, PASSWORD).andExpect(jsonPath("$.code").value("OK")).andReturn());
    String secondAccess = secondLogin.get("accessToken").asText();
    String secondRefresh = secondLogin.get("refreshToken").asText();
    String newPassword = "NewPassw0rd456";
    mockMvc
        .perform(
            post("/api/me/password")
                .with(bearer(secondAccess))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"oldPassword\":\""
                        + PASSWORD
                        + "\",\"newPassword\":\""
                        + newPassword
                        + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"));
    refresh(secondRefresh).andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));

    JsonNode finalLogin =
        data(
            login(username, newPassword)
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.user.mustChangePassword").value(false))
                .andReturn());
    mockMvc
        .perform(get("/api/me/posts").with(bearer(finalLogin.get("accessToken").asText())))
        .andExpect(status().isOk());
  }

  @Test
  void refreshLogoutReuseAndPasswordHashShouldBeEnforced() throws Exception {
    String suffix = Long.toString(System.nanoTime());
    String email = "token-" + suffix + "@example.com";
    String username = userName("token", suffix);
    registerAndVerify(email, username);
    UserDO user = userMapper.selectForAuthByUsername(username);
    assertThat(user.getPasswordHash()).startsWith("$2a$").isNotEqualTo(PASSWORD);
    JsonNode data =
        data(login(username, PASSWORD).andExpect(jsonPath("$.code").value("OK")).andReturn());
    String access = data.get("accessToken").asText();
    String refresh = data.get("refreshToken").asText();
    JsonNode rotated = data(refresh(refresh).andExpect(jsonPath("$.code").value("OK")).andReturn());
    refresh(refresh).andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
    String rotatedRefresh = rotated.get("refreshToken").asText();
    mockMvc
        .perform(
            post("/api/auth/logout")
                .with(bearer(access))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + rotatedRefresh + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"));
    refresh(rotatedRefresh).andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
  }

  @Test
  void forgedExpiredAnonymousAndForbiddenRequestsShouldReturnJson401Or403() throws Exception {
    mockMvc
        .perform(get("/api/auth/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
    mockMvc
        .perform(get("/api/auth/me").with(bearer("not-a-token")))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("TOKEN_INVALID"));
    String expired =
        Jwts.builder()
            .subject("1")
            .claim("role", "USER")
            .claim("type", "access")
            .issuedAt(new Date(System.currentTimeMillis() - 2000))
            .expiration(new Date(System.currentTimeMillis() - 1000))
            .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)))
            .compact();
    mockMvc
        .perform(get("/api/auth/me").with(bearer(expired)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));
    String suffix = Long.toString(System.nanoTime());
    String username = userName("admin", suffix);
    registerAndVerify("admin-test-" + suffix + "@example.com", username);
    JsonNode userLogin =
        data(login(username, PASSWORD).andExpect(jsonPath("$.code").value("OK")).andReturn());
    mockMvc
        .perform(get("/test/admin").with(bearer(userLogin.get("accessToken").asText())))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  private ResultActions register(String email, String username) throws Exception {
    return mockMvc.perform(
        post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                "{\"email\":\""
                    + email
                    + "\",\"username\":\""
                    + username
                    + "\",\"password\":\""
                    + PASSWORD
                    + "\"}"));
  }

  private void registerAndVerify(String email, String username) throws Exception {
    register(email, username).andExpect(status().isOk());
    String code = codeStore.find(CodePurpose.VERIFY_EMAIL, email);
    mockMvc
        .perform(
            post("/api/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}"))
        .andExpect(status().isOk());
  }

  private ResultActions login(String identifier, String password) throws Exception {
    return mockMvc.perform(
        post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"identifier\":\"" + identifier + "\",\"password\":\"" + password + "\"}"));
  }

  private ResultActions refresh(String token) throws Exception {
    return mockMvc.perform(
        post("/api/auth/refresh")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"refreshToken\":\"" + token + "\"}"));
  }

  private JsonNode data(MvcResult result) throws Exception {
    return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
  }

  private RequestPostProcessor bearer(String token) {
    return request -> {
      request.addHeader("Authorization", "Bearer " + token);
      return request;
    };
  }

  private String userName(String prefix, String suffix) {
    return prefix + suffix.substring(suffix.length() - 8);
  }
}
