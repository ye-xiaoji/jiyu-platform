package com.jiyu.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jiyu.AbstractIntegrationTest;
import com.jiyu.common.security.JwtTokenProvider;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** 管理端用户和概览集成测试；覆盖权限、分页筛选、禁用语义与数据保留。 */
@AutoConfigureMockMvc
class AdminUserIntegrationTest extends AbstractIntegrationTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private JwtTokenProvider jwtTokenProvider;

  private long adminId;
  private long adminTargetId;
  private long targetId;
  private String adminToken;
  private String userToken;
  private String targetToken;
  private String targetUsername;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    targetUsername = "managed-user-" + suffix;
    targetId = insertUser(targetUsername, targetUsername + "@example.com", "USER");
    adminId = insertUser("managed-admin-" + suffix, "admin-" + suffix + "@example.com", "ADMIN");
    adminTargetId =
        insertUser("second-admin-" + suffix, "second-admin-" + suffix + "@example.com", "ADMIN");
    long otherUserId =
        insertUser("managed-other-" + suffix, "other-" + suffix + "@example.com", "USER");
    adminToken = jwtTokenProvider.createAccessToken(adminId, "ADMIN");
    userToken = jwtTokenProvider.createAccessToken(otherUserId, "USER");
    targetToken = jwtTokenProvider.createAccessToken(targetId, "USER");
    seedTargetBusinessRows();
  }

  @Test
  void adminCanListUsersWithPaginationStatusKeywordAndSortWithoutPasswordHash() throws Exception {
    mockMvc
        .perform(get("/api/admin/users").header("Authorization", "Bearer " + userToken))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    mockMvc
        .perform(get("/api/admin/users").header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items").isArray())
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.total").isNumber())
        .andExpect(jsonPath("$.data.items[0].passwordHash").doesNotExist());
    mockMvc
        .perform(
            get("/api/admin/users")
                .header("Authorization", "Bearer " + adminToken)
                .param("status", "NORMAL")
                .param("keyword", targetUsername)
                .param("sort", "username_asc"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.items[0].id").value(targetId))
        .andExpect(jsonPath("$.data.items[0].username").value(targetUsername));
    mockMvc
        .perform(
            get("/api/admin/users")
                .header("Authorization", "Bearer " + adminToken)
                .param("sort", "not_allowed"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void statusChangeOnlyAllowsNormalDisabledAndKeepsBusinessRows() throws Exception {
    Map<String, Integer> before = businessCounts();
    mockMvc
        .perform(
            patch("/api/admin/users/" + targetId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DISABLED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("DISABLED"));
    mockMvc
        .perform(get("/api/auth/me").header("Authorization", "Bearer " + targetToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));

    long versionAfterDisable = versionOf(targetId);
    mockMvc
        .perform(
            patch("/api/admin/users/" + targetId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DISABLED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("DISABLED"));
    assertThat(versionOf(targetId)).isEqualTo(versionAfterDisable);

    mockMvc
        .perform(
            patch("/api/admin/users/" + targetId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"NORMAL\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("NORMAL"));
    mockMvc
        .perform(
            patch("/api/admin/users/" + adminId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DISABLED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("SELF_STATUS_CHANGE_FORBIDDEN"));
    mockMvc
        .perform(
            patch("/api/admin/users/" + adminTargetId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DISABLED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("ADMIN_STATUS_CHANGE_FORBIDDEN"));
    mockMvc
        .perform(
            patch("/api/admin/users/" + targetId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"UNVERIFIED\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("USER_STATUS_INVALID"));
    assertThat(businessCounts()).isEqualTo(before);
  }

  @Test
  void overviewReturnsAllGroupsFromOneAdminEndpoint() throws Exception {
    mockMvc
        .perform(get("/api/admin/overview").header("Authorization", "Bearer " + userToken))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/admin/overview").header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.users.total").isNumber())
        .andExpect(jsonPath("$.data.users.normal").isNumber())
        .andExpect(jsonPath("$.data.users.disabled").isNumber())
        .andExpect(jsonPath("$.data.users.unverified").isNumber())
        .andExpect(jsonPath("$.data.products.onSale").isNumber())
        .andExpect(jsonPath("$.data.products.offShelf").isNumber())
        .andExpect(jsonPath("$.data.products.recommended").isNumber())
        .andExpect(jsonPath("$.data.products.skuTotal").isNumber())
        .andExpect(jsonPath("$.data.orders.total").isNumber())
        .andExpect(jsonPath("$.data.orders.pendingProcessing").isNumber())
        .andExpect(jsonPath("$.data.orders.pendingStatuses[0]").value("PENDING_PAYMENT"))
        .andExpect(jsonPath("$.data.purchaseIntents.total").isNumber())
        .andExpect(jsonPath("$.data.content.postTotal").isNumber())
        .andExpect(jsonPath("$.data.content.postVisible").isNumber())
        .andExpect(jsonPath("$.data.content.postHidden").isNumber())
        .andExpect(jsonPath("$.data.content.articleTotal").isNumber())
        .andExpect(jsonPath("$.data.content.commentTotal").isNumber());
  }

  private void seedTargetBusinessRows() {
    long productId =
        jdbcTemplate.queryForObject("SELECT id FROM product ORDER BY id LIMIT 1", Long.class);
    long skuId =
        jdbcTemplate.queryForObject("SELECT id FROM product_sku ORDER BY id LIMIT 1", Long.class);
    long postId =
        jdbcTemplate.queryForObject(
            "INSERT INTO post(user_id, type, text, images, visibility_status) VALUES (?, 'DEVLOG', '用户测试动态', '[]'::jsonb, 'VISIBLE') RETURNING id",
            Long.class,
            targetId);
    long articleId =
        jdbcTemplate.queryForObject(
            "INSERT INTO article(user_id, category, title, content, visibility_status) VALUES (?, 'SOFTWARE', '用户测试文章', '正文', 'VISIBLE') RETURNING id",
            Long.class,
            targetId);
    jdbcTemplate.update(
        "INSERT INTO comment(target_type, target_id, user_id, content, visibility_status) VALUES ('POST', ?, ?, '评论', 'VISIBLE')",
        postId,
        targetId);
    jdbcTemplate.update(
        "INSERT INTO content_like(user_id, target_type, target_id) VALUES (?, 'POST', ?)",
        targetId,
        postId);
    jdbcTemplate.update(
        "INSERT INTO favorite(user_id, target_type, target_id) VALUES (?, 'ARTICLE', ?)",
        targetId,
        articleId);
    jdbcTemplate.update(
        "INSERT INTO purchase_intent(user_id, product_id, sku_id, type, message, status) VALUES (?, ?, ?, 'CONSULT', '咨询', 'PENDING')",
        targetId,
        productId,
        skuId);
    String orderNo = "ADM" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
    long orderId =
        jdbcTemplate.queryForObject(
            "INSERT INTO orders(user_id, order_no, total_price_cents, contact_name, contact_email, client_request_id) VALUES (?, ?, 100, '用户', 'user@example.com', ?) RETURNING id",
            Long.class,
            targetId,
            orderNo,
            "admin-user-" + UUID.randomUUID());
    jdbcTemplate.update(
        "INSERT INTO order_item(order_id, sku_id, product_id, title_snapshot, cover_url_snapshot, spec_label_snapshot, spec_snapshot, price_cents_snapshot, quantity) VALUES (?, ?, ?, '商品快照', 'https://example.com/cover.png', '标准版', '{}'::jsonb, 100, 1)",
        orderId,
        skuId,
        productId);
  }

  private Map<String, Integer> businessCounts() {
    Map<String, Integer> counts = new LinkedHashMap<>();
    for (String table :
        new String[] {
          "post",
          "article",
          "comment",
          "purchase_intent",
          "orders",
          "order_item",
          "favorite",
          "content_like"
        }) {
      counts.put(
          table, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class));
    }
    return counts;
  }

  private long versionOf(long id) {
    return jdbcTemplate.queryForObject("SELECT version FROM sys_user WHERE id = ?", Long.class, id);
  }

  private long insertUser(String username, String email, String role) {
    return jdbcTemplate.queryForObject(
        "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) VALUES (?, ?, 'test', '管理测试用户', ?, 'NORMAL', TRUE) RETURNING id",
        Long.class,
        username,
        email,
        role);
  }
}
