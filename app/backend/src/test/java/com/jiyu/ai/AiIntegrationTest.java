package com.jiyu.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.jiyu.AbstractIntegrationTest;
import com.jiyu.ai.infrastructure.redis.AiQuotaStore;
import com.jiyu.common.security.JwtTokenProvider;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/** AI 用户端和管理端集成测试；模型使用固定测试替身，不访问外网。 */
@AutoConfigureMockMvc
class AiIntegrationTest extends AbstractIntegrationTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbc;
  @Autowired private JwtTokenProvider jwt;
  @Autowired private PasswordEncoder passwordEncoder;
  @Autowired private AiQuotaStore quotaStore;

  private long userId;
  private long otherId;
  private String token;
  private String otherToken;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    userId = insertUser("ai-user-" + suffix, "ai-user-" + suffix + "@example.com", "USER");
    otherId = insertUser("ai-other-" + suffix, "ai-other-" + suffix + "@example.com", "USER");
    token = jwt.createAccessToken(userId, "USER");
    otherToken = jwt.createAccessToken(otherId, "USER");
  }

  @Test
  void createsChineseSessionSendsMessageAndRecordsMetadata() throws Exception {
    String sessionResponse =
        mockMvc
            .perform(
                post("/api/ai/sessions")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.title").value("新会话"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    long sessionId =
        JsonMapper.builder().build().readTree(sessionResponse).path("data").path("id").asLong();

    mockMvc
        .perform(
            post("/api/ai/sessions/" + sessionId + "/messages")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"请用中文解释 HTTP 状态码\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.assistantMessage.role").value("ASSISTANT"))
        .andExpect(jsonPath("$.data.assistantMessage.content").value("这是测试环境的固定中文回答。"));

    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM ai_message WHERE session_id = ?", Integer.class, sessionId))
        .isEqualTo(2);
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM ai_call_log WHERE session_id = ?", String.class, sessionId))
        .isEqualTo("SUCCESS");
    assertThat(
            jdbc.queryForObject(
                "SELECT prompt_tokens FROM ai_call_log WHERE session_id = ?",
                Integer.class,
                sessionId))
        .isEqualTo(12);
  }

  @Test
  void modelFailureAndLengthFailureDoNotSaveAssistantMessage() throws Exception {
    long lengthSession = createSession();
    mockMvc
        .perform(
            post("/api/ai/sessions/" + lengthSession + "/messages")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"__AI_LENGTH__\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("AI_UNAVAILABLE"))
        .andExpect(jsonPath("$.message").value("模型未完成回答，请重试"));
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM ai_message WHERE session_id = ?",
                Integer.class,
                lengthSession))
        .isEqualTo(1);
    assertThat(
            jdbc.queryForObject(
                "SELECT error_code FROM ai_call_log WHERE session_id = ?",
                String.class,
                lengthSession))
        .isEqualTo("GENERATION_LENGTH");

    long networkSession = createSession();
    mockMvc
        .perform(
            post("/api/ai/sessions/" + networkSession + "/messages")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"__AI_FAILURE__\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("AI_UNAVAILABLE"));
    assertThat(
            jdbc.queryForObject(
                "SELECT error_code FROM ai_call_log WHERE session_id = ?",
                String.class,
                networkSession))
        .isEqualTo("NETWORK_ERROR");
  }

  @Test
  void quotaAndMessageValidationAreEnforcedWithoutCallingModel() throws Exception {
    for (int index = 0; index < 20; index++) {
      quotaStore.increment(userId, LocalDate.now(), java.time.Duration.ofHours(1));
    }
    long sessionId = createSession();
    mockMvc
        .perform(
            post("/api/ai/sessions/" + sessionId + "/messages")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"正常问题\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("AI_QUOTA_EXCEEDED"));

    String longMessage = "a".repeat(2001);
    mockMvc
        .perform(
            post("/api/ai/sessions/" + sessionId + "/messages")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"" + longMessage + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void sessionsAreIsolatedAndDeletionIsPhysical() throws Exception {
    long sessionId = createSession();
    mockMvc
        .perform(
            post("/api/ai/sessions/" + sessionId + "/messages")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"删除前的统计验证\"}"))
        .andExpect(status().isOk());

    String adminSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    long adminId =
        insertUser(
            "ai-stat-admin-" + adminSuffix,
            "ai-stat-admin-" + adminSuffix + "@example.com",
            "ADMIN");
    String adminToken = jwt.createAccessToken(adminId, "ADMIN");
    JsonNode statsBefore = jsonData(get("/api/admin/ai/stats"), adminToken);
    JsonNode overviewBefore = jsonData(get("/api/admin/overview"), adminToken);
    int logCountBefore = jdbc.queryForObject("SELECT COUNT(*) FROM ai_call_log", Integer.class);
    int sessionCountBefore = jdbc.queryForObject("SELECT COUNT(*) FROM ai_session", Integer.class);

    mockMvc
        .perform(
            get("/api/ai/sessions/" + sessionId).header("Authorization", "Bearer " + otherToken))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("AI_SESSION_NOT_FOUND"));
    mockMvc
        .perform(delete("/api/ai/sessions/" + sessionId).header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM ai_session WHERE id = ?", Integer.class, sessionId))
        .isZero();
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM ai_message WHERE session_id = ?", Integer.class, sessionId))
        .isZero();
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ai_call_log", Integer.class))
        .isEqualTo(logCountBefore);
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM ai_call_log WHERE session_id IS NULL", Integer.class))
        .isEqualTo(logCountBefore);
    JsonNode statsAfter = jsonData(get("/api/admin/ai/stats"), adminToken);
    JsonNode overviewAfter = jsonData(get("/api/admin/overview"), adminToken);
    assertThat(statsAfter.path("callTotal").asInt())
        .isEqualTo(statsBefore.path("callTotal").asInt());
    assertThat(statsAfter.path("successTotal").asInt())
        .isEqualTo(statsBefore.path("successTotal").asInt());
    assertThat(statsAfter.path("sessionTotal").asInt()).isEqualTo(sessionCountBefore - 1);
    assertThat(overviewAfter.path("ai").path("callTotal").asInt())
        .isEqualTo(overviewBefore.path("ai").path("callTotal").asInt());
  }

  @Test
  void adminStatsContainMetadataOnlyAndNonAdminIsForbidden() throws Exception {
    mockMvc
        .perform(get("/api/admin/ai/stats").header("Authorization", "Bearer " + token))
        .andExpect(status().isForbidden());
    String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    String adminEmail = "ai-admin-" + suffix + "@example.com";
    long adminId = insertUser("ai-admin-" + suffix, adminEmail, "ADMIN");
    String adminToken = jwt.createAccessToken(adminId, "ADMIN");
    String response =
        mockMvc
            .perform(get("/api/admin/ai/stats").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.callTotal").exists())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode data = JsonMapper.builder().build().readTree(response).path("data");
    assertThat(data.toString()).doesNotContain("content");
  }

  private long createSession() throws Exception {
    String response =
        mockMvc
            .perform(
                post("/api/ai/sessions")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
  }

  private JsonNode jsonData(
      org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
      String accessToken)
      throws Exception {
    String response =
        mockMvc
            .perform(request.header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonMapper.builder().build().readTree(response).path("data");
  }

  private long insertUser(String username, String email, String role) {
    return jdbc.queryForObject(
        "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) "
            + "VALUES (?, ?, ?, 'AI 测试用户', ?, 'NORMAL', TRUE) RETURNING id",
        Long.class,
        username,
        email,
        passwordEncoder.encode("AiPass123"),
        role);
  }
}
