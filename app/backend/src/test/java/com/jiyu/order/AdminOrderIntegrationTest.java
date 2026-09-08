package com.jiyu.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.AbstractIntegrationTest;
import com.jiyu.common.security.JwtTokenProvider;
import com.jiyu.order.application.OrderService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** 管理员订单接口、方法级权限和超时取消集成测试。 */
@AutoConfigureMockMvc
class AdminOrderIntegrationTest extends AbstractIntegrationTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private JwtTokenProvider jwtTokenProvider;
  @Autowired private OrderService orderService;

  private long userId;
  private long skuId;
  private String userToken;
  private String adminToken;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    userId =
        insertUser(
            "admin-order-user-" + suffix, "admin-order-user-" + suffix + "@example.com", "USER");
    long adminId =
        insertUser(
            "admin-order-admin-" + suffix, "admin-order-admin-" + suffix + "@example.com", "ADMIN");
    userToken = jwtTokenProvider.createAccessToken(userId, "USER");
    adminToken = jwtTokenProvider.createAccessToken(adminId, "ADMIN");
    long categoryId =
        jdbcTemplate.queryForObject(
            "INSERT INTO product_category(name, sort, status) VALUES (?, 1, 'ENABLED') RETURNING id",
            Long.class,
            "后台订单分类-" + suffix);
    long productId =
        jdbcTemplate.queryForObject(
            "INSERT INTO product(title, category_id, cover_url, images, params, status) VALUES (?, ?, 'https://example.com/admin-order.png', '[]'::jsonb, '{}'::jsonb, 'ON_SALE') RETURNING id",
            Long.class,
            "后台订单商品-" + suffix,
            categoryId);
    skuId =
        jdbcTemplate.queryForObject(
            "INSERT INTO product_sku(product_id, spec_label, spec, price_cents, stock, status) VALUES (?, '标准版', '{\"label\":\"admin-order\"}'::jsonb, 1000, 20, 'ENABLED') RETURNING id",
            Long.class,
            productId);
  }

  @Test
  void adminShouldListAnyUserOrderAndAdvanceOnlyValidStates() throws Exception {
    long orderId = createPendingOrder("admin-flow-key-12345678", 1);
    payAsUser(orderId);

    mockMvc
        .perform(get("/api/admin/orders").header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"))
        .andExpect(jsonPath("$.data.items[0].id").value(orderId))
        .andExpect(jsonPath("$.data.items[0].userId").value(userId));
    mockMvc
        .perform(
            get("/api/admin/orders")
                .param("status", "PAID")
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items[0].status").value("PAID"));
    mockMvc
        .perform(
            get("/api/admin/orders/" + orderId).header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.userId").value(userId))
        .andExpect(jsonPath("$.data.status").value("PAID"));
    mockMvc
        .perform(
            post("/api/admin/orders/" + orderId + "/ship")
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("SHIPPED"));
    mockMvc
        .perform(
            post("/api/admin/orders/" + orderId + "/complete")
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    mockMvc
        .perform(
            post("/api/admin/orders/" + orderId + "/ship")
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("ORDER_STATE_INVALID"));
    mockMvc
        .perform(get("/api/admin/orders/999999999").header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
  }

  @Test
  void userAndAnonymousShouldNotAccessAdminOrderEndpoints() throws Exception {
    mockMvc
        .perform(get("/api/admin/orders").header("Authorization", "Bearer " + userToken))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    mockMvc
        .perform(get("/api/admin/orders"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
    mockMvc
        .perform(post("/api/admin/orders/1/ship").header("Authorization", "Bearer " + userToken))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void expiredPendingOrderShouldCancelAndRestoreOnlyOnce() throws Exception {
    long expiredOrderId = createPendingOrder("expired-key-12345678", 2);
    long freshOrderId = createPendingOrder("fresh-key-12345678", 1);
    long paidOrderId = createPendingOrder("paid-key-12345678", 1);
    payAsUser(paidOrderId);
    long shippedOrderId = createPendingOrder("shipped-key-12345678", 1);
    payAsUser(shippedOrderId);
    mockMvc
        .perform(
            post("/api/admin/orders/" + shippedOrderId + "/ship")
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("SHIPPED"));

    jdbcTemplate.update(
        "UPDATE orders SET created_at = CURRENT_TIMESTAMP - INTERVAL '31 minutes' WHERE id IN (?, ?, ?)",
        expiredOrderId,
        paidOrderId,
        shippedOrderId);
    assertThat(stock()).isEqualTo(15);

    orderService.cancelExpiredOrders();

    mockMvc
        .perform(
            get("/api/admin/orders/" + expiredOrderId)
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    mockMvc
        .perform(
            get("/api/admin/orders/" + freshOrderId)
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"));
    mockMvc
        .perform(
            get("/api/admin/orders/" + paidOrderId).header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("PAID"));
    mockMvc
        .perform(
            get("/api/admin/orders/" + shippedOrderId)
                .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("SHIPPED"));
    assertThat(stock()).isEqualTo(17);

    orderService.cancelExpiredOrders();
    assertThat(stock()).isEqualTo(17);
  }

  private long createPendingOrder(String key, int quantity) throws Exception {
    String response =
        mockMvc
            .perform(
                post("/api/orders")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"source\":\"BUY_NOW\",\"skuId\":"
                            + skuId
                            + ",\"quantity\":"
                            + quantity
                            + ",\"idempotencyKey\":\""
                            + key
                            + "\",\"contactName\":\"后台测试用户\",\"contactEmail\":\"admin-order@example.com\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("OK"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode data = objectMapper.readTree(response).path("data");
    return data.path("id").asLong();
  }

  private void payAsUser(long orderId) throws Exception {
    mockMvc
        .perform(
            post("/api/orders/" + orderId + "/pay")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"mockResult\":\"SUCCESS\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("PAID"));
  }

  private int stock() {
    return jdbcTemplate.queryForObject(
        "SELECT stock FROM product_sku WHERE id = ?", Integer.class, skuId);
  }

  private long insertUser(String username, String email, String role) {
    return jdbcTemplate.queryForObject(
        "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) VALUES (?, ?, 'test', '订单管理员测试用户', ?, 'NORMAL', TRUE) RETURNING id",
        Long.class,
        username,
        email,
        role);
  }
}
