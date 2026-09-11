package com.jiyu.community;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.json.JsonMapper;
import com.jiyu.AbstractIntegrationTest;
import com.jiyu.common.security.JwtTokenProvider;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** 管理员内容隐藏、恢复、删除与用户端反枚举契约集成测试。 */
@AutoConfigureMockMvc
class AdminContentIntegrationTest extends AbstractIntegrationTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private JwtTokenProvider jwtTokenProvider;

  private String userToken;
  private String adminToken;
  private long userId;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    userId =
        insertUser("content-user-" + suffix, "content-user-" + suffix + "@example.com", "USER");
    long adminId =
        insertUser("content-admin-" + suffix, "content-admin-" + suffix + "@example.com", "ADMIN");
    userToken = jwtTokenProvider.createAccessToken(userId, "USER");
    adminToken = jwtTokenProvider.createAccessToken(adminId, "ADMIN");
  }

  @Test
  void hiddenContentIsInvisibleAndRestoreIsIdempotent() throws Exception {
    long postId = createPost("待隐藏动态");
    mockMvc
        .perform(
            post("/api/favorites/toggle")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"targetType\":\"POST\",\"targetId\":" + postId + ",\"content\":\"评论\"}"))
        .andExpect(status().isOk());

    mockMvc
        .perform(
            patch("/api/admin/content/posts/" + postId + "/visibility")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.visibilityStatus").value("HIDDEN"));
    mockMvc
        .perform(
            patch("/api/admin/content/posts/" + postId + "/visibility")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.visibilityStatus").value("HIDDEN"));

    mockMvc
        .perform(
            get("/api/posts")
                .header("Authorization", "Bearer " + userToken)
                .param("authorId", String.valueOf(userId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items.length()").value(0));
    mockMvc
        .perform(get("/api/posts/" + postId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
    mockMvc
        .perform(
            post("/api/likes/toggle")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
    mockMvc
        .perform(
            post("/api/favorites/toggle")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
    mockMvc
        .perform(
            get("/api/comments")
                .param("targetType", "POST")
                .param("targetId", String.valueOf(postId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
    mockMvc
        .perform(get("/api/me/posts").header("Authorization", "Bearer " + userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items.length()").value(0));
    mockMvc
        .perform(get("/api/me/favorites").header("Authorization", "Bearer " + userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items.length()").value(0));
    mockMvc
        .perform(get("/api/admin/content/posts").header("Authorization", "Bearer " + userToken))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(
            patch("/api/admin/content/posts/" + postId + "/visibility")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.visibilityStatus").value("VISIBLE"));
    mockMvc
        .perform(
            patch("/api/admin/content/posts/" + postId + "/visibility")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.visibilityStatus").value("VISIBLE"));
  }

  @Test
  void hiddenParentReplyIsInvisibleAndDeleteCleansRelationsIdempotently() throws Exception {
    long articleId = createArticle();
    long parentId = createComment(articleId, null, "父评论");
    long childId = createComment(articleId, parentId, "子回复");
    mockMvc
        .perform(
            patch("/api/admin/content/comments/" + parentId + "/visibility")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":true}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            get("/api/comments")
                .param("targetType", "ARTICLE")
                .param("targetId", String.valueOf(articleId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items.length()").value(0));

    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"targetType\":\"ARTICLE\",\"targetId\":"
                        + articleId
                        + ",\"parentId\":"
                        + parentId
                        + ",\"content\":\"隐藏评论下的回复\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));

    mockMvc
        .perform(
            delete("/api/admin/content/comments/" + parentId)
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            delete("/api/admin/content/comments/" + parentId)
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk());
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comment WHERE id IN (?, ?)",
                Integer.class,
                parentId,
                childId))
        .isZero();

    mockMvc
        .perform(
            post("/api/favorites/toggle")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"ARTICLE\",\"targetId\":" + articleId + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/likes/toggle")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"ARTICLE\",\"targetId\":" + articleId + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            delete("/api/admin/content/articles/" + articleId)
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            delete("/api/admin/content/articles/" + articleId)
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk());
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM favorite WHERE target_type = 'ARTICLE' AND target_id = ?",
                Integer.class,
                articleId))
        .isZero();
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM content_like WHERE target_type = 'ARTICLE' AND target_id = ?",
                Integer.class,
                articleId))
        .isZero();
  }

  private long createPost(String text) throws Exception {
    String response =
        mockMvc
            .perform(
                post("/api/posts")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"type\":\"DEVLOG\",\"text\":\"" + text + "\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
  }

  private long createArticle() throws Exception {
    String response =
        mockMvc
            .perform(
                post("/api/articles")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"category\":\"SOFTWARE\",\"title\":\"后台文章\",\"content\":\"正文\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
  }

  private long createComment(long articleId, Long parentId, String content) throws Exception {
    String parent = parentId == null ? "" : ",\"parentId\":" + parentId;
    String response =
        mockMvc
            .perform(
                post("/api/comments")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"targetType\":\"ARTICLE\",\"targetId\":"
                            + articleId
                            + parent
                            + ",\"content\":\""
                            + content
                            + "\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
  }

  private long insertUser(String username, String email, String role) {
    return jdbcTemplate.queryForObject(
        "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) "
            + "VALUES (?, ?, 'test', '内容用户', ?, 'NORMAL', TRUE) RETURNING id",
        Long.class,
        username,
        email,
        role);
  }
}
