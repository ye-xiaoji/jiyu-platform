package com.jiyu.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.AbstractIntegrationTest;
import com.jiyu.auth.domain.CodePurpose;
import com.jiyu.auth.infrastructure.storage.InMemoryVerificationCodeStore;
import com.jiyu.common.security.JwtTokenProvider;
import com.jiyu.user.domain.UserStatus;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** 账号闭环集成测试，覆盖验证码用途、邮箱安全、密码重置、会话吊销和我的评论。 */
@AutoConfigureMockMvc
class AccountIntegrationTest extends AbstractIntegrationTest {
  private static final String PASSWORD = "Passw0rd123";

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private JdbcTemplate jdbc;
  @Autowired private PasswordEncoder passwordEncoder;
  @Autowired private JwtTokenProvider jwt;
  @Autowired private UserMapper userMapper;
  @Autowired private InMemoryVerificationCodeStore codeStore;

  @Test
  void verificationPurposesAreIsolatedAndResetCodeIsEnumerationSafe() throws Exception {
    String suffix = UUID.randomUUID().toString().replace("-", "");
    String email = "purpose-" + suffix + "@example.com";
    String username = "purpose" + suffix.substring(0, 8);
    register(email, username).andExpect(jsonPath("$.code").value("OK"));
    codeStore.save(CodePurpose.REGISTER, email, "123456", Duration.ofMinutes(10));
    postJson(
            "/api/auth/password-reset/confirm",
            "{\"email\":\"" + email + "\",\"code\":\"123456" + "\",\"newPassword\":\"Newpass123\"}")
        .andExpect(jsonPath("$.code").value("VERIFICATION_CODE_INVALID"));

    String unknown = "unknown-" + suffix + "@example.com";
    postJson("/api/auth/password-reset/send-code", "{\"email\":\"" + unknown + "\"}")
        .andExpect(jsonPath("$.code").value("OK"));
    postJson("/api/auth/password-reset/send-code", "{\"email\":\"" + email + "\"}")
        .andExpect(jsonPath("$.code").value("OK"));
    postJson("/api/auth/password-reset/send-code", "{\"email\":\"" + unknown + "\"}")
        .andExpect(jsonPath("$.code").value("RESEND_TOO_FREQUENT"));
    postJson("/api/auth/password-reset/send-code", "{\"email\":\"" + email + "\"}")
        .andExpect(jsonPath("$.code").value("RESEND_TOO_FREQUENT"));
  }

  @Test
  void resetPasswordActivatesUnverifiedAndRevokesOldRefreshToken() throws Exception {
    String suffix = UUID.randomUUID().toString().replace("-", "");
    String email = "reset-" + suffix + "@example.com";
    long userId = insertUser("reset" + suffix.substring(0, 8), email, UserStatus.NORMAL);
    jdbc.update("UPDATE sys_user SET must_change_password = TRUE WHERE id = ?", userId);
    JsonNode session =
        data(login(email, PASSWORD).andExpect(jsonPath("$.code").value("OK")).andReturn());
    String oldRefreshToken = session.get("refreshToken").asText();
    postJson("/api/auth/password-reset/send-code", "{\"email\":\"" + email + "\"}")
        .andExpect(jsonPath("$.code").value("OK"));
    String code = codeStore.find(CodePurpose.RESET_PASSWORD, email);
    postJson(
            "/api/auth/password-reset/confirm",
            "{\"email\":\""
                + email
                + "\",\"code\":\""
                + code
                + "\",\"newPassword\":\"Newpass123\"}")
        .andExpect(jsonPath("$.code").value("OK"));
    assertThat(userMapper.selectById(userId).getStatus()).isEqualTo(UserStatus.NORMAL);
    assertThat(userMapper.selectById(userId).getMustChangePassword()).isFalse();
    refresh(oldRefreshToken).andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
    login(email, PASSWORD).andExpect(jsonPath("$.code").value("CREDENTIALS_INVALID"));
    login(email, "Newpass123").andExpect(jsonPath("$.code").value("OK"));

    String unverifiedEmail = "reset-unverified-" + suffix + "@example.com";
    long unverifiedId =
        insertUser("unverified" + suffix.substring(0, 8), unverifiedEmail, UserStatus.UNVERIFIED);
    postJson("/api/auth/password-reset/send-code", "{\"email\":\"" + unverifiedEmail + "\"}")
        .andExpect(jsonPath("$.code").value("OK"));
    String unverifiedCode = codeStore.find(CodePurpose.RESET_PASSWORD, unverifiedEmail);
    postJson(
            "/api/auth/password-reset/confirm",
            "{\"email\":\""
                + unverifiedEmail
                + "\",\"code\":\""
                + unverifiedCode
                + "\",\"newPassword\":\"Newpass123\"}")
        .andExpect(jsonPath("$.code").value("OK"));
    assertThat(userMapper.selectById(unverifiedId).getStatus()).isEqualTo(UserStatus.NORMAL);

    String disabledEmail = "reset-disabled-" + suffix + "@example.com";
    insertUser("disabled" + suffix.substring(0, 8), disabledEmail, UserStatus.DISABLED);
    postJson("/api/auth/password-reset/send-code", "{\"email\":\"" + disabledEmail + "\"}")
        .andExpect(jsonPath("$.code").value("OK"));
    String disabledCode = codeStore.find(CodePurpose.RESET_PASSWORD, disabledEmail);
    postJson(
            "/api/auth/password-reset/confirm",
            "{\"email\":\""
                + disabledEmail
                + "\",\"code\":\""
                + disabledCode
                + "\",\"newPassword\":\"Newpass123\"}")
        .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
  }

  @Test
  void emailChangeRequiresPasswordUsesNewEmailCodeAndRevokesSession() throws Exception {
    String suffix = UUID.randomUUID().toString().replace("-", "");
    String email = "email-" + suffix + "@example.com";
    String newEmail = "new-email-" + suffix + "@example.com";
    insertUser("email" + suffix.substring(0, 8), email, UserStatus.NORMAL);
    JsonNode session =
        data(login(email, PASSWORD).andExpect(jsonPath("$.code").value("OK")).andReturn());
    String access = session.get("accessToken").asText();
    String refresh = session.get("refreshToken").asText();
    postJson(
            "/api/me/email/send-code", "{\"newEmail\":\"" + newEmail + "\",\"password\":\"wrong\"}")
        .andExpect(status().isUnauthorized());
    mockMvc
        .perform(
            post("/api/me/email/send-code")
                .with(bearer(access))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"newEmail\":\"" + newEmail + "\",\"password\":\"wrong\"}"))
        .andExpect(jsonPath("$.code").value("CREDENTIALS_INVALID"));
    assertThat(codeStore.find(CodePurpose.CHANGE_EMAIL, newEmail)).isNull();
    mockMvc
        .perform(
            post("/api/me/email/send-code")
                .with(bearer(access))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"newEmail\":\"" + newEmail + "\",\"password\":\"" + PASSWORD + "\"}"))
        .andExpect(jsonPath("$.code").value("OK"));
    String code = codeStore.find(CodePurpose.CHANGE_EMAIL, newEmail);
    mockMvc
        .perform(
            patch("/api/me/email")
                .with(bearer(access))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"newEmail\":\""
                        + newEmail
                        + "\",\"password\":\""
                        + PASSWORD
                        + "\",\"code\":\""
                        + code
                        + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"))
        .andExpect(jsonPath("$.data.email").value(newEmail));
    refresh(refresh).andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));

    postJson(
            "/api/me/email/send-code",
            "{\"newEmail\":\"" + newEmail + "\",\"password\":\"" + PASSWORD + "\"}")
        .andExpect(status().isUnauthorized());

    mockMvc
        .perform(
            post("/api/me/email/send-code")
                .with(bearer(access))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"newEmail\":\"" + newEmail + "\",\"password\":\"" + PASSWORD + "\"}"))
        .andExpect(jsonPath("$.code").value("EMAIL_UNCHANGED"));

    String occupiedEmail = "occupied-" + suffix + "@example.com";
    insertUser("occupied" + suffix.substring(0, 8), occupiedEmail, UserStatus.NORMAL);
    mockMvc
        .perform(
            post("/api/me/email/send-code")
                .with(bearer(access))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"newEmail\":\"" + occupiedEmail + "\",\"password\":\"" + PASSWORD + "\"}"))
        .andExpect(jsonPath("$.code").value("OK"));
    String occupiedCode = codeStore.find(CodePurpose.CHANGE_EMAIL, occupiedEmail);
    mockMvc
        .perform(
            patch("/api/me/email")
                .with(bearer(access))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"newEmail\":\""
                        + occupiedEmail
                        + "\",\"password\":\""
                        + PASSWORD
                        + "\",\"code\":\""
                        + occupiedCode
                        + "\"}"))
        .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));

    String unverifiedEmail = "email-unverified-" + suffix + "@example.com";
    long unverifiedId =
        insertUser("emailunv" + suffix.substring(0, 8), unverifiedEmail, UserStatus.UNVERIFIED);
    String unverifiedAccess = jwt.createAccessToken(unverifiedId, "USER");
    String activatedEmail = "activated-" + suffix + "@example.com";
    mockMvc
        .perform(
            post("/api/me/email/send-code")
                .with(bearer(unverifiedAccess))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"newEmail\":\"" + activatedEmail + "\",\"password\":\"" + PASSWORD + "\"}"))
        .andExpect(jsonPath("$.code").value("OK"));
    String activatedCode = codeStore.find(CodePurpose.CHANGE_EMAIL, activatedEmail);
    mockMvc
        .perform(
            patch("/api/me/email")
                .with(bearer(unverifiedAccess))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"newEmail\":\""
                        + activatedEmail
                        + "\",\"password\":\""
                        + PASSWORD
                        + "\",\"code\":\""
                        + activatedCode
                        + "\"}"))
        .andExpect(jsonPath("$.code").value("OK"));
    assertThat(userMapper.selectById(unverifiedId).getStatus()).isEqualTo(UserStatus.NORMAL);
    assertThat(userMapper.selectById(unverifiedId).getEmailVerified()).isTrue();
  }

  @Test
  void myCommentsKeepHiddenAndDeletedTargetsAndExcludeOtherUsers() throws Exception {
    String suffix = UUID.randomUUID().toString().replace("-", "");
    String email = "comment-" + suffix + "@example.com";
    long userId = insertUser("comment" + suffix.substring(0, 8), email, UserStatus.NORMAL);
    long otherId =
        insertUser(
            "other" + suffix.substring(0, 8),
            "other-" + suffix + "@example.com",
            UserStatus.NORMAL);
    String token = jwt.createAccessToken(userId, "USER");
    long postId = insertPost(userId, "被删除的动态");
    long articleId = insertArticle(userId, "保留的文章");
    jdbc.update(
        "INSERT INTO comment(target_type, target_id, user_id, content, visibility_status) VALUES ('POST', ?, ?, '动态评论', 'VISIBLE')",
        postId,
        userId);
    jdbc.update(
        "INSERT INTO comment(target_type, target_id, user_id, content, visibility_status) VALUES ('ARTICLE', ?, ?, '隐藏评论', 'HIDDEN')",
        articleId,
        userId);
    jdbc.update(
        "INSERT INTO comment(target_type, target_id, user_id, content, visibility_status) VALUES ('ARTICLE', ?, ?, '他人评论', 'VISIBLE')",
        articleId,
        otherId);
    jdbc.update("DELETE FROM post WHERE id = ?", postId);

    mockMvc
        .perform(get("/api/me/comments").with(bearer(token)).param("sort", "created_asc"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(2))
        .andExpect(jsonPath("$.data.items[0].targetExists").value(false))
        .andExpect(jsonPath("$.data.items[0].targetTitle").value(nullValue()))
        .andExpect(jsonPath("$.data.items[1].visibilityStatus").value("HIDDEN"))
        .andExpect(jsonPath("$.data.items[1].targetExists").value(true))
        .andExpect(jsonPath("$.data.items[1].targetTitle").value("保留的文章"));
  }

  @Test
  void commentsParameterValidationReturnsBadRequest() throws Exception {
    String suffix = UUID.randomUUID().toString().replace("-", "");
    long userId =
        insertUser(
            "validation" + suffix.substring(0, 8),
            "validation-" + suffix + "@example.com",
            UserStatus.NORMAL);
    String token = jwt.createAccessToken(userId, "USER");

    mockMvc
        .perform(get("/api/me/comments").with(bearer(token)).param("sort", "bogus"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(get("/api/me/comments").with(bearer(token)).param("page", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(get("/api/me/comments").with(bearer(token)).param("size", "999"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  private long insertUser(String username, String email, UserStatus status) {
    return jdbc.queryForObject(
        "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) VALUES (?, ?, ?, '账号测试用户', 'USER', ?, ?) RETURNING id",
        Long.class,
        username,
        email,
        passwordEncoder.encode(PASSWORD),
        status.name(),
        status == UserStatus.NORMAL);
  }

  private long insertPost(long userId, String text) {
    return jdbc.queryForObject(
        "INSERT INTO post(user_id, type, text, images, visibility_status) VALUES (?, 'DEVLOG', ?, '[]'::jsonb, 'VISIBLE') RETURNING id",
        Long.class,
        userId,
        text);
  }

  private long insertArticle(long userId, String title) {
    return jdbc.queryForObject(
        "INSERT INTO article(user_id, category, title, content, visibility_status) VALUES (?, 'SOFTWARE', ?, '正文', 'VISIBLE') RETURNING id",
        Long.class,
        userId,
        title);
  }

  private ResultActions register(String email, String username) throws Exception {
    return postJson(
        "/api/auth/register",
        "{\"email\":\""
            + email
            + "\",\"username\":\""
            + username
            + "\",\"password\":\""
            + PASSWORD
            + "\"}");
  }

  private ResultActions login(String identifier, String password) throws Exception {
    return postJson(
        "/api/auth/login",
        "{\"identifier\":\"" + identifier + "\",\"password\":\"" + password + "\"}");
  }

  private ResultActions postJson(String path, String body) throws Exception {
    return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private ResultActions refresh(String token) throws Exception {
    return mockMvc.perform(
        post("/api/auth/refresh")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"refreshToken\":\"" + token + "\"}"));
  }

  private JsonNode data(MvcResult result) throws Exception {
    JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    return data == null || data.isNull() ? null : data;
  }

  private RequestPostProcessor bearer(String token) {
    return request -> {
      request.addHeader("Authorization", "Bearer " + token);
      return request;
    };
  }
}
