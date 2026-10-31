package com.jiyu.order;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jiyu.AbstractIntegrationTest;
import com.jiyu.common.security.JwtTokenProvider;
import com.jiyu.product.infrastructure.persistence.ProductSkuMapper;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 订单接口集成测试；覆盖来源、快照、幂等、库存回补、支付状态和用户隔离。
 */
@AutoConfigureMockMvc
class OrderIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @SpyBean
    private ProductSkuMapper skuMapper;

    private String userToken;
    private String otherUserToken;
    private long userId;
    private long skuId;
    private long secondSkuId;
    private long productId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        userId = insertUser("order-user-" + suffix, "order-user-" + suffix + "@example.com");
        long otherUserId = insertUser("order-other-" + suffix, "order-other-" + suffix + "@example.com");
        userToken = jwtTokenProvider.createAccessToken(userId, "USER");
        otherUserToken = jwtTokenProvider.createAccessToken(otherUserId, "USER");
        long categoryId = insertCategory("订单分类-" + suffix);
        productId = insertProduct("订单测试商品-" + suffix, categoryId, "ON_SALE");
        skuId = insertSku(productId, "标准版", 199900L, 10, "ENABLED");
        secondSkuId = insertSku(productId, "专业版", 299900L, 10, "ENABLED");
    }

    @Test
    void cartCreateShouldSnapshotConsumeCartAndBeIdempotent() throws Exception {
        jdbcTemplate.update("INSERT INTO cart_item(user_id, sku_id, quantity) VALUES (?, ?, 2)", userId, skuId);
        String body = createBody("CART", null, null, "cart-key-12345678");

        String response = mockMvc
                .perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.totalPriceCents").value(399800))
                .andExpect(jsonPath("$.data.items[0].title").value("订单测试商品-" + productSuffix())).andReturn()
                .getResponse().getContentAsString();
        long orderId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(response).path("data")
                .path("id").asLong();

        mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(orderId));
        org.assertj.core.api.Assertions
                .assertThat(
                        jdbcTemplate.queryForObject("SELECT stock FROM product_sku WHERE id = ?", Integer.class, skuId))
                .isEqualTo(8);
        org.assertj.core.api.Assertions.assertThat(
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cart_item WHERE user_id = ?", Integer.class, userId))
                .isZero();
    }

    @Test
    void paymentFailureShouldBeRetryableAndCancelShouldRestoreStock() throws Exception {
        String body = createBody("BUY_NOW", skuId, 2, "buy-key-12345678");
        String response = mockMvc
                .perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT")).andReturn()
                .getResponse().getContentAsString();
        long orderId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(response).path("data")
                .path("id").asLong();

        mockMvc.perform(post("/api/orders/" + orderId + "/pay").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"mockResult\":\"FAILURE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("MOCK_PAYMENT_FAILED"));
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELLED"));
        org.assertj.core.api.Assertions
                .assertThat(
                        jdbcTemplate.queryForObject("SELECT stock FROM product_sku WHERE id = ?", Integer.class, skuId))
                .isEqualTo(10);
        mockMvc.perform(post("/api/orders/" + orderId + "/pay").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"mockResult\":\"SUCCESS\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("ORDER_STATE_INVALID"));
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("ORDER_STATE_INVALID"));
        org.assertj.core.api.Assertions
                .assertThat(
                        jdbcTemplate.queryForObject("SELECT stock FROM product_sku WHERE id = ?", Integer.class, skuId))
                .isEqualTo(10);
    }

    @Test
    void successfulPaymentShouldAggregateSalesOnceFromOrderItems() throws Exception {
        jdbcTemplate.update("INSERT INTO cart_item(user_id, sku_id, quantity) VALUES (?, ?, ?)", userId, skuId, 2);
        jdbcTemplate.update("INSERT INTO cart_item(user_id, sku_id, quantity) VALUES (?, ?, ?)", userId, secondSkuId,
                3);
        String response = mockMvc
                .perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content(createBody("CART", null, null,
                                "sales-key-12345678")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK")).andReturn().getResponse()
                .getContentAsString();
        long orderId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(response).path("data")
                .path("id").asLong();

        mockMvc.perform(post("/api/orders/" + orderId + "/pay").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"mockResult\":\"SUCCESS\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PAID"));
        org.assertj.core.api.Assertions.assertThat(
                jdbcTemplate.queryForObject("SELECT sales FROM product WHERE id = ?", Integer.class, productId))
                .isEqualTo(5);

        mockMvc.perform(post("/api/orders/" + orderId + "/pay").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"mockResult\":\"SUCCESS\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("ORDER_STATE_INVALID"));
        org.assertj.core.api.Assertions.assertThat(
                jdbcTemplate.queryForObject("SELECT sales FROM product WHERE id = ?", Integer.class, productId))
                .isEqualTo(5);
    }

    @Test
    void paidOrderShouldKeepSnapshotAndRejectOtherUser() throws Exception {
        String body = createBody("BUY_NOW", skuId, 1, "snapshot-key-12345678");
        String response = mockMvc
                .perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long orderId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(response).path("data")
                .path("id").asLong();
        jdbcTemplate.update("UPDATE product SET title = ? WHERE id = ?", "商品已改名", productId);
        jdbcTemplate.update("UPDATE product_sku SET price_cents = ? WHERE id = ?", 999L, skuId);

        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].title").value("订单测试商品-" + productSuffix()))
                .andExpect(jsonPath("$.data.items[0].priceCents").value(199900));
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        mockMvc.perform(get("/api/orders/" + orderId)).andExpect(status().isUnauthorized());
    }

    @Test
    void emptyCartAndInsufficientStockShouldNotCreateOrder() throws Exception {
        mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content(createBody("CART", null, null, "empty-key-12345678")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("EMPTY_CART"));
        mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createBody("BUY_NOW", skuId, 11, "stock-key-12345678"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
        org.assertj.core.api.Assertions.assertThat(
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id = ?", Integer.class, userId))
                .isZero();
    }

    @Test
    void overflowingOrderAmountShouldReturnBusinessErrorAndCreateNothing() throws Exception {
        jdbcTemplate.update("UPDATE product_sku SET price_cents = ? WHERE id = ?", Long.MAX_VALUE, skuId);

        mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content(createBody("BUY_NOW", skuId, 2,
                        "overflow-key-123456"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("ORDER_AMOUNT_INVALID"));
        org.assertj.core.api.Assertions.assertThat(
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id = ?", Integer.class, userId))
                .isZero();
    }

    @Test
    void staleSkuVersionShouldReturnStockConflict() throws Exception {
        doAnswer(invocation -> 0).when(skuMapper).deductStock(anyLong(), anyLong(), anyInt());

        mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createBody("BUY_NOW", skuId, 1, "conflict-key-123456"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("ORDER_STOCK_CONFLICT"));
        // 业务异常会把当前测试事务标记为回滚；提前结束它，才能在事务外验证没有落单。
        TestTransaction.end();
        org.assertj.core.api.Assertions.assertThat(
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id = ?", Integer.class, userId))
                .isZero();
    }

    private String suffix;

    private String productSuffix() {
        return suffix;
    }

    private String createBody(String source, Long requestSkuId, Integer quantity, String key) {
        String sku = requestSkuId == null ? "null" : requestSkuId.toString();
        String qty = quantity == null ? "null" : quantity.toString();
        return "{\"source\":\"" + source + "\",\"skuId\":" + sku + ",\"quantity\":" + qty + ",\"idempotencyKey\":\""
                + key + "\",\"contactName\":\"测试用户\",\"contactEmail\":\"order@example.com\"}";
    }

    private long insertUser(String username, String email) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) VALUES (?, ?, 'test', '测试用户', 'USER', 'NORMAL', TRUE) RETURNING id",
                Long.class, username, email);
    }

    private long insertCategory(String name) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO product_category(name, sort, status) VALUES (?, 1, 'ENABLED') RETURNING id", Long.class,
                name);
    }

    private long insertProduct(String title, long categoryId, String status) {
        suffix = title.substring(title.length() - 8);
        return jdbcTemplate.queryForObject(
                "INSERT INTO product(title, category_id, cover_url, images, params, status) VALUES (?, ?, 'https://example.com/order.png', '[]'::jsonb, '{}'::jsonb, ?) RETURNING id",
                Long.class, title, categoryId, status);
    }

    private long insertSku(long productId, String specLabel, long priceCents, int stock, String status) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO product_sku(product_id, spec_label, spec, price_cents, stock, status) VALUES (?, ?, '{\"label\":\"order\"}'::jsonb, ?, ?, ?) RETURNING id",
                Long.class, productId, specLabel, priceCents, stock, status);
    }
}
