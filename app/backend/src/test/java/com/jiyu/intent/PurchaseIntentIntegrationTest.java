package com.jiyu.intent;

import static org.assertj.core.api.Assertions.assertThat;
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

/**
 * 购买意愿集成测试；验证幂等、本人隔离、状态流转和不触碰订单库存销量。
 */
@AutoConfigureMockMvc
class PurchaseIntentIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String userToken;
    private String otherUserToken;
    private String adminToken;
    private long productId;
    private long skuId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long userId = insertUser("intent-user-" + suffix, "intent-user-" + suffix + "@example.com");
        long otherUserId = insertUser("intent-other-" + suffix, "intent-other-" + suffix + "@example.com");
        long adminId = insertUser("intent-admin-" + suffix, "intent-admin-" + suffix + "@example.com", "ADMIN");
        userToken = jwtTokenProvider.createAccessToken(userId, "USER");
        otherUserToken = jwtTokenProvider.createAccessToken(otherUserId, "USER");
        adminToken = jwtTokenProvider.createAccessToken(adminId, "ADMIN");
        long categoryId = jdbcTemplate.queryForObject(
                "INSERT INTO product_category(name, sort, status) VALUES (?, 1, 'ENABLED') RETURNING id", Long.class,
                "意向分类-" + suffix);
        productId = jdbcTemplate.queryForObject(
                "INSERT INTO product(title, category_id, cover_url, sales, status) VALUES (?, ?, 'https://example.com/intent.png', 7, 'ON_SALE') RETURNING id",
                Long.class, "意向商品-" + suffix, categoryId);
        skuId = jdbcTemplate.queryForObject(
                "INSERT INTO product_sku(product_id, spec_label, spec, price_cents, stock, status) VALUES (?, '标准版', '{}'::jsonb, 1999, 5, 'ENABLED') RETURNING id",
                Long.class, productId);
    }

    @Test
    void shouldBeIdempotentAndKeepOrdersStockAndSalesUntouched() throws Exception {
        int stockBefore = stock();
        int salesBefore = sales();
        long orderItemsBefore = orderItems();
        String first = mockMvc
                .perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + ",\"skuId\":" + skuId
                                + ",\"type\":\"PURCHASE\",\"message\":\"需要用于实验室\",\"contact\":\"wx-intent\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING")).andReturn()
                .getResponse().getContentAsString();
        long intentId = JsonMapper.builder().build().readTree(first).path("data").path("id").asLong();

        mockMvc.perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + productId + ",\"skuId\":" + skuId
                        + ",\"type\":\"PURCHASE\",\"message\":\"需要用于实验室\",\"contact\":\"wx-intent\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(intentId))
                .andExpect(jsonPath("$.data.message").value("需要用于实验室"));

        String updatedAtBeforeDuplicate = updatedAt(intentId);
        mockMvc.perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + productId + ",\"skuId\":" + skuId
                        + ",\"type\":\"PURCHASE\",\"message\":\"重复提交\",\"contact\":\"wx-intent\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("PURCHASE_INTENT_DUPLICATED"))
                .andExpect(jsonPath("$.message").value("你对该商品的同类意向仍在处理中，可在“我的购买意愿”查看或撤回"));
        assertThat(updatedAt(intentId)).isEqualTo(updatedAtBeforeDuplicate);

        mockMvc.perform(get("/api/me/purchase-intents").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].productTitle").value(org.hamcrest.Matchers.startsWith("意向商品-")));
        mockMvc.perform(post("/api/purchase-intents/" + intentId + "/cancel").header("Authorization",
                "Bearer " + otherUserToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("CONTENT_NOT_FOUND"));
        mockMvc.perform(
                post("/api/purchase-intents/" + intentId + "/cancel").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELED"));
        mockMvc.perform(
                post("/api/purchase-intents/" + intentId + "/cancel").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELED"));

        assertThat(stock()).isEqualTo(stockBefore);
        assertThat(sales()).isEqualTo(salesBefore);
        assertThat(orderItems()).isEqualTo(orderItemsBefore);
    }

    @Test
    void adminCanFilterAndAdvanceStatusButUserCannotAccessAdminList() throws Exception {
        String response = mockMvc
                .perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + ",\"type\":\"CONSULT\",\"message\":\"请介绍接口\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long intentId = JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();

        mockMvc.perform(get("/api/admin/purchase-intents").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/purchase-intents").header("Authorization", "Bearer " + adminToken)
                .param("status", "PENDING").param("type", "CONSULT").param("productId", String.valueOf(productId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].id").value(intentId))
                .andExpect(
                        jsonPath("$.data.items[0].email").value(org.hamcrest.Matchers.containsString("intent-user-")))
                .andExpect(jsonPath("$.data.items[0].skuId").doesNotExist());
        mockMvc.perform(patch("/api/admin/purchase-intents/" + intentId + "/status")
                .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONTACTED\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONTACTED"));
        mockMvc.perform(patch("/api/admin/purchase-intents/" + intentId + "/status")
                .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CLOSED\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
    }

    @Test
    void cannotCreateIntentForOffShelfProduct() throws Exception {
        jdbcTemplate.update("UPDATE product SET status = 'OFF_SHELF' WHERE id = ?", productId);

        mockMvc.perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + productId + ",\"type\":\"CONSULT\",\"message\":\"下架商品不应提交\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void disabledSkuCannotBeSelectedButProductIntentStillWorks() throws Exception {
        jdbcTemplate.update("UPDATE product_sku SET status = 'DISABLED' WHERE id = ?", skuId);

        mockMvc.perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + productId + ",\"skuId\":" + skuId
                        + ",\"type\":\"PURCHASE\",\"message\":\"停用规格不应提交\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SKU_UNAVAILABLE"));

        mockMvc.perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + productId + ",\"type\":\"CONSULT\",\"message\":\"商品级咨询仍可提交\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"));
    }

    @Test
    void missingOrForeignSkuShouldKeepValidationAndNotCreateIntent() throws Exception {
        mockMvc.perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + productId + ",\"skuId\":9223372036854775807,\"type\":\"PURCHASE\",\"message\":\"test\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SKU_UNAVAILABLE"));
        long foreignProductId = jdbcTemplate.queryForObject("SELECT product_id FROM product_sku WHERE id = ?", Long.class, skuId);
        // 将已有 SKU 关联到另一商品，验证归属检查而非仅检查 SKU 存在。
        long anotherProduct = jdbcTemplate.queryForObject(
                "INSERT INTO product(title, category_id, cover_url, status) SELECT 'foreign', category_id, cover_url, 'ON_SALE' FROM product WHERE id = ? RETURNING id",
                Long.class, productId);
        jdbcTemplate.update("UPDATE product_sku SET product_id = ? WHERE id = ?", anotherProduct, skuId);
        mockMvc.perform(post("/api/purchase-intents").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + foreignProductId + ",\"skuId\":" + skuId + ",\"type\":\"PURCHASE\",\"message\":\"test\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SKU_UNAVAILABLE"));
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM purchase_intent WHERE product_id = ?", Long.class, productId)).isZero();
    }

    private int stock() {
        return jdbcTemplate.queryForObject("SELECT stock FROM product_sku WHERE id = ?", Integer.class, skuId);
    }

    private int sales() {
        return jdbcTemplate.queryForObject("SELECT sales FROM product WHERE id = ?", Integer.class, productId);
    }

    private String updatedAt(long intentId) {
        return jdbcTemplate.queryForObject("SELECT updated_at::text FROM purchase_intent WHERE id = ?", String.class,
                intentId);
    }

    private long orderItems() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_item WHERE product_id = ?", Long.class,
                productId);
    }

    private long insertUser(String username, String email) {
        return insertUser(username, email, "USER");
    }

    private long insertUser(String username, String email, String role) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) VALUES (?, ?, 'test', '意向测试用户', ?, 'NORMAL', TRUE) RETURNING id",
                Long.class, username, email, role);
    }
}
