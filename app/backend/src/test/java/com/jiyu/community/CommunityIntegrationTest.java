package com.jiyu.community;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/** 技术社区接口集成测试；覆盖公开浏览、发布、评论回复、本人删除和内容隔离。 */
@AutoConfigureMockMvc
class CommunityIntegrationTest extends AbstractIntegrationTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private JwtTokenProvider jwtTokenProvider;

  private String userToken;
  private String otherToken;
  private long userId;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    userId = insertUser("community-user-" + suffix, "community-user-" + suffix + "@example.com");
    long otherId =
        insertUser("community-other-" + suffix, "community-other-" + suffix + "@example.com");
    userToken = jwtTokenProvider.createAccessToken(userId, "USER");
    otherToken = jwtTokenProvider.createAccessToken(otherId, "USER");
  }

  @Test
  void anonymousCanBrowseAndOwnerCanDeletePostWithComments() throws Exception {
    mockMvc
        .perform(get("/api/posts"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"));
    String response =
        mockMvc
            .perform(
                post("/api/posts")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"type\":\"PROJECT\",\"text\":\"社区测试动态\",\"images\":[\"https://example.com/a.png\"]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.isOwner").value(true))
            .andReturn()
            .getResponse()
            .getContentAsString();
    long postId = JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();

    String commentResponse =
        mockMvc
            .perform(
                post("/api/comments")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"targetType\":\"POST\",\"targetId\":"
                            + postId
                            + ",\"content\":\"一级评论\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long commentId =
        JsonMapper.builder().build().readTree(commentResponse).path("data").path("id").asLong();
    String replyResponse =
        mockMvc
            .perform(
                post("/api/comments")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"targetType\":\"POST\",\"targetId\":"
                            + postId
                            + ",\"parentId\":"
                            + commentId
                            + ",\"content\":\"一级回复\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.parentId").value(commentId))
            .andReturn()
            .getResponse()
            .getContentAsString();
    long replyId =
        JsonMapper.builder().build().readTree(replyResponse).path("data").path("id").asLong();
    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"targetType\":\"POST\",\"targetId\":"
                        + postId
                        + ",\"parentId\":"
                        + replyId
                        + ",\"content\":\"多级回复\"}"))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(
            delete("/api/comments/" + commentId).header("Authorization", "Bearer " + otherToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
    mockMvc
        .perform(
            delete("/api/comments/" + commentId).header("Authorization", "Bearer " + userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"));
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comment WHERE target_type = 'POST' AND target_id = ?",
                Integer.class,
                postId))
        .isZero();
    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"targetType\":\"POST\",\"targetId\":" + postId + ",\"content\":\"用于级联验证\"}"))
        .andExpect(status().isOk());

    mockMvc
        .perform(delete("/api/posts/" + postId).header("Authorization", "Bearer " + otherToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
    mockMvc
        .perform(delete("/api/posts/" + postId).header("Authorization", "Bearer " + userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"));
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comment WHERE target_type = 'POST' AND target_id = ?",
                Integer.class,
                postId))
        .isZero();
    mockMvc
        .perform(get("/api/posts/" + postId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
  }

  @Test
  void articleCategoryAndCommentValidationShouldBeEnforced() throws Exception {
    String response =
        mockMvc
            .perform(
                post("/api/articles")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"category\":\"ROS_ROS2\",\"title\":\"ROS2 实践\",\"summary\":\"摘要\",\"content\":\"正文\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.category").value("ROS_ROS2"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    long articleId =
        JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"targetType\":\"ARTICLE\",\"targetId\":"
                        + articleId
                        + ",\"parentId\":999999999,\"content\":\"父评论不存在\"}"))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"targetType\":\"ARTICLE\",\"targetId\":"
                        + articleId
                        + ",\"content\":\"文章评论\"}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/articles?category=ROS_ROS2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items[0].id").value(articleId));
    mockMvc
        .perform(
            post("/api/posts")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"type\":\"HELP\",\"text\":\"冲突\",\"images\":[\"https://example.com/a.png\"],\"videoUrl\":\"https://example.com/a.mp4\"}"))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":999999999,\"content\":\"无目标\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
    mockMvc
        .perform(
            delete("/api/articles/" + articleId).header("Authorization", "Bearer " + userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"));
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comment WHERE target_type = 'ARTICLE' AND target_id = ?",
                Integer.class,
                articleId))
        .isZero();
  }

  @Test
  void postSortsUseInteractionScoreAndKeepVisibleTotalConsistent() throws Exception {
    long oldPopularId = createPost(userToken, "DEVLOG", "旧帖高互动");
    long newQuietId = createPost(userToken, "DEVLOG", "新帖低互动");
    mockMvc
        .perform(
            post("/api/likes/toggle")
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + oldPopularId + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/favorites/toggle")
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + oldPopularId + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"targetType\":\"POST\",\"targetId\":"
                        + oldPopularId
                        + ",\"content\":\"高互动评论\"}"))
        .andExpect(status().isOk());
    jdbcTemplate.update(
        "UPDATE post SET created_at = CURRENT_TIMESTAMP - INTERVAL '8 days' WHERE id = ?",
        oldPopularId);

    mockMvc
        .perform(get("/api/posts"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items[0].id").value(newQuietId))
        .andExpect(jsonPath("$.data.total").value(2));
    mockMvc
        .perform(get("/api/posts").param("sort", "recommended"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items[0].id").value(oldPopularId))
        .andExpect(jsonPath("$.data.total").value(2));
    mockMvc
        .perform(get("/api/posts").param("sort", "hot"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items[0].id").value(newQuietId))
        .andExpect(jsonPath("$.data.total").value(2));
    mockMvc
        .perform(get("/api/posts").param("sort", "invalid"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void helpPostStatusDefaultsIsIdempotentAndOwnerOnly() throws Exception {
    String response =
        mockMvc
            .perform(
                post("/api/posts")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"type\":\"HELP\",\"text\":\"求助状态\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.helpStatus").value("OPEN"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    long postId = JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
    mockMvc
        .perform(
            patch("/api/posts/" + postId + "/help-status")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.helpStatus").value("RESOLVED"));
    mockMvc
        .perform(
            patch("/api/posts/" + postId + "/help-status")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.helpStatus").value("RESOLVED"));
    mockMvc
        .perform(
            patch("/api/posts/" + postId + "/help-status")
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"OPEN\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));

    long regularPostId = createPost(userToken, "DEVLOG", "普通动态");
    mockMvc
        .perform(
            patch("/api/posts/" + regularPostId + "/help-status")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(get("/api/posts/" + postId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.helpStatus").value("RESOLVED"));
    mockMvc
        .perform(get("/api/posts/" + regularPostId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.helpStatus").value(org.hamcrest.Matchers.nullValue()));
  }

  @Test
  void writeEndpointsRequireAuthentication() throws Exception {
    mockMvc
        .perform(
            post("/api/posts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"DEVLOG\",\"text\":\"匿名\"}"))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(delete("/api/comments/1")).andExpect(status().isUnauthorized());
    mockMvc
        .perform(
            put("/api/posts/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"DEVLOG\",\"text\":\"匿名编辑\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void ownerCanEditContentButOtherUsersCannotAndCountersRemain() throws Exception {
    String postResponse =
        mockMvc
            .perform(
                post("/api/posts")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"type\":\"DEVLOG\",\"text\":\"编辑前\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long postId =
        JsonMapper.builder().build().readTree(postResponse).path("data").path("id").asLong();
    String beforeCreatedAt =
        jdbcTemplate.queryForObject(
            "SELECT created_at::text FROM post WHERE id = ?", String.class, postId);
    mockMvc
        .perform(
            post("/api/likes/toggle")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/favorites/toggle")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            put("/api/posts/" + postId)
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"type\":\"PROJECT\",\"text\":\"编辑后\",\"images\":[\"https://example.com/edited.png\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.text").value("编辑后"))
        .andExpect(jsonPath("$.data.likeCount").value(1))
        .andExpect(jsonPath("$.data.favoriteCount").value(1));
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT user_id FROM post WHERE id = ?", Long.class, postId))
        .isEqualTo(userId);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT created_at::text FROM post WHERE id = ?", String.class, postId))
        .isEqualTo(beforeCreatedAt);
    mockMvc
        .perform(
            put("/api/posts/" + postId)
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"HELP\",\"text\":\"越权编辑\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));

    String articleResponse =
        mockMvc
            .perform(
                post("/api/articles")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"category\":\"SOFTWARE\",\"title\":\"编辑前文章\",\"content\":\"旧正文\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long articleId =
        JsonMapper.builder().build().readTree(articleResponse).path("data").path("id").asLong();
    mockMvc
        .perform(
            post("/api/comments")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"targetType\":\"ARTICLE\",\"targetId\":"
                        + articleId
                        + ",\"content\":\"保留的评论\"}"))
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
            post("/api/favorites/toggle")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"ARTICLE\",\"targetId\":" + articleId + "}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            put("/api/articles/" + articleId)
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"category\":\"ALGORITHM\",\"title\":\"编辑后文章\",\"summary\":\"摘要\",\"content\":\"# 新正文\\n\\n```java\\nint x = 1;\\n```\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("编辑后文章"))
        .andExpect(jsonPath("$.data.likeCount").value(1))
        .andExpect(jsonPath("$.data.favoriteCount").value(1))
        .andExpect(jsonPath("$.data.content").value("# 新正文\n\n```java\nint x = 1;\n```"));
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comment WHERE target_type = 'ARTICLE' AND target_id = ?",
                Integer.class,
                articleId))
        .isEqualTo(1);
    mockMvc
        .perform(
            put("/api/articles/" + articleId)
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"category\":\"ALGORITHM\",\"title\":\"超长文章\",\"content\":\""
                        + "a".repeat(20001)
                        + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("正文过长"));
  }

  private long insertUser(String username, String email) {
    return jdbcTemplate.queryForObject(
        "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) VALUES (?, ?, 'test', '社区用户', 'USER', 'NORMAL', TRUE) RETURNING id",
        Long.class,
        username,
        email);
  }

  private long createPost(String token, String type, String text) throws Exception {
    String response =
        mockMvc
            .perform(
                post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"type\":\"" + type + "\",\"text\":\"" + text + "\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
  }
}
