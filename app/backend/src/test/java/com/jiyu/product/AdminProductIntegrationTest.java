package com.jiyu.product;

import static org.assertj.core.api.Assertions.assertThat;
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

/**
 * 管理端商品与 SKU 编辑集成测试；覆盖权限、推荐标记、版本冲突和订单快照隔离。
 */
@AutoConfigureMockMvc
class AdminProductIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String userToken;
    private String adminToken;
    private long categoryId;
    private long productId;
    private long skuId;
    private String productTitle;

    @Test
    void favoriteShouldNotInvalidateAdminEditVersion() throws Exception {
        Long version = jdbcTemplate.queryForObject("SELECT version FROM product WHERE id = ?", Long.class, productId);
        mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"PRODUCT\",\"targetId\":" + productId + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.favorited").value(true));
        assertThat(jdbcTemplate.queryForObject("SELECT version FROM product WHERE id = ?", Long.class, productId))
                .isEqualTo(version);
        mockMvc.perform(patch("/api/admin/products/" + productId + "/recommendation")
                .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"recommended\":true,\"version\":" + version + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.favoriteCount").value(5));
    }

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long userId = insertUser("product-user-" + suffix, "product-user-" + suffix + "@example.com");
        long adminId = insertUser("product-admin-" + suffix, "product-admin-" + suffix + "@example.com", "ADMIN");
        userToken = jwtTokenProvider.createAccessToken(userId, "USER");
        adminToken = jwtTokenProvider.createAccessToken(adminId, "ADMIN");
        categoryId = jdbcTemplate.queryForObject(
                "INSERT INTO product_category(name, sort, status) VALUES (?, 1, 'ENABLED') RETURNING id", Long.class,
                "后台商品分类-" + suffix);
        productTitle = "后台商品-" + suffix;
        productId = jdbcTemplate.queryForObject(
                "INSERT INTO product(title, category_id, cover_url, images, params, sales, favorite_count, status) "
                        + "VALUES (?, ?, 'https://example.com/cover.png', '[\"https://example.com/one.png\"]'::jsonb, '{}'::jsonb, 12, 4, 'ON_SALE') RETURNING id",
                Long.class, productTitle, categoryId);
        skuId = jdbcTemplate.queryForObject(
                "INSERT INTO product_sku(product_id, spec_label, spec, price_cents, stock, status) "
                        + "VALUES (?, '标准版', '{\"color\":\"黑\"}'::jsonb, 1999, 5, 'ENABLED') RETURNING id",
                Long.class, productId);
    }

    @Test
    void adminCanFilterRecommendAndEditProductAndSkuWithVersion() throws Exception {
        mockMvc.perform(get("/api/products/" + productId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images[0]").value("https://example.com/one.png"))
                .andExpect(jsonPath("$.data.params").isMap())
                .andExpect(jsonPath("$.data.skus[0].spec.color").value("黑"));
        mockMvc.perform(get("/api/admin/products/" + productId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.images[0]").value("https://example.com/one.png"))
                .andExpect(jsonPath("$.data.params").isMap())
                .andExpect(jsonPath("$.data.skus[0].spec.color").value("黑"));
        mockMvc.perform(get("/api/admin/products").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/products").header("Authorization", "Bearer " + adminToken)
                .param("categoryId", String.valueOf(categoryId)).param("status", "ON_SALE")
                .param("recommended", "false")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value(productId))
                .andExpect(jsonPath("$.data.items[0].totalStock").value(5))
                .andExpect(jsonPath("$.data.items[0].recommended").value(false));

        String recommendedResponse = mockMvc
                .perform(patch("/api/admin/products/" + productId + "/recommendation")
                        .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recommended\":true,\"version\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.recommended").value(true))
                .andExpect(jsonPath("$.data.sales").value(12)).andExpect(jsonPath("$.data.favoriteCount").value(4))
                .andReturn().getResponse().getContentAsString();
        long productVersion = JsonMapper.builder().build().readTree(recommendedResponse).path("data").path("version")
                .asLong();

        mockMvc.perform(patch("/api/admin/products/" + productId + "/recommendation")
                .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"recommended\":true,\"version\":" + productVersion + "}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recommended").value(true))
                .andExpect(jsonPath("$.data.version").value(productVersion))
                .andExpect(jsonPath("$.data.sales").value(12)).andExpect(jsonPath("$.data.favoriteCount").value(4));

        mockMvc.perform(get("/api/products").param("sort", "recommended")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value(productId))
                .andExpect(jsonPath("$.data.items[0].recommended").value(true));

        mockMvc.perform(put("/api/admin/products/" + productId).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"后台商品已更新\",\"subtitle\":\"新副标题\",\"brand\":\"机域\",\"categoryId\":" + categoryId
                        + ",\"coverUrl\":\"https://example.com/new.png\",\"images\":[\"https://example.com/new.png\"],\"params\":{\"轴\":\"铝\"},\"status\":\"OFF_SHELF\",\"version\":"
                        + productVersion + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("后台商品已更新"))
                .andExpect(jsonPath("$.data.status").value("OFF_SHELF"));
        mockMvc.perform(get("/api/admin/products/" + productId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.images").isArray())
                .andExpect(jsonPath("$.data.images[0]").value("https://example.com/new.png"))
                .andExpect(jsonPath("$.data.params").isMap())
                .andExpect(jsonPath("$.data.params.轴").value("铝"));
        mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"source\":\"BUY_NOW\",\"skuId\":" + skuId
                        + ",\"quantity\":1,\"idempotencyKey\":\"off-shelf-123456\",\"contactName\":\"测试\",\"contactEmail\":\"test@example.com\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SKU_UNAVAILABLE"));

        mockMvc.perform(put("/api/admin/products/" + productId + "/skus/" + skuId)
                .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"specLabel\":\"标准版新\",\"spec\":{\"color\":\"银\"},\"priceCents\":2999,\"stock\":3,\"status\":\"DISABLED\",\"version\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.priceCents").value(2999))
                .andExpect(jsonPath("$.data.stock").value(3)).andExpect(jsonPath("$.data.status").value("DISABLED"));
        mockMvc.perform(get("/api/admin/products/" + productId + "/skus").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].spec").isMap())
                .andExpect(jsonPath("$.data[0].spec.color").value("银"));
        jdbcTemplate.update("UPDATE product SET status = 'ON_SALE' WHERE id = ?", productId);
        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.images[0]").value("https://example.com/new.png"))
                .andExpect(jsonPath("$.data.params.轴").value("铝"));
        mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"source\":\"BUY_NOW\",\"skuId\":" + skuId
                        + ",\"quantity\":1,\"idempotencyKey\":\"disabled-sku-123456\",\"contactName\":\"测试\",\"contactEmail\":\"test@example.com\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SKU_UNAVAILABLE"));
        mockMvc.perform(put("/api/admin/products/" + productId + "/skus/" + skuId)
                .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"specLabel\":\"再次修改\",\"spec\":{},\"priceCents\":1,\"stock\":0,\"status\":\"ENABLED\",\"version\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
    }

    @Test
    void productAndSkuChangesDoNotRewriteExistingOrderSnapshot() throws Exception {
        String response = mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"source\":\"BUY_NOW\",\"skuId\":" + skuId
                        + ",\"quantity\":1,\"idempotencyKey\":\"product-snapshot-123\",\"contactName\":\"测试\",\"contactEmail\":\"test@example.com\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].priceCents").value(1999)).andReturn()
                .getResponse().getContentAsString();
        long orderId = JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
        jdbcTemplate.update("UPDATE product SET title = '当前商品名' WHERE id = ?", productId);
        jdbcTemplate.update("UPDATE product_sku SET price_cents = 9999, stock = 2 WHERE id = ?", skuId);

        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].title").value(productTitle))
                .andExpect(jsonPath("$.data.items[0].priceCents").value(1999))
                .andExpect(jsonPath("$.data.items[0].spec").isMap())
                .andExpect(jsonPath("$.data.items[0].spec.color").value("黑"));
        assertThat(jdbcTemplate.queryForObject("SELECT stock FROM product_sku WHERE id = ?", Integer.class, skuId))
                .isEqualTo(2);
    }

    @Test
    void skuPriceAndStockShouldRejectValuesAboveBusinessBounds() throws Exception {
        mockMvc.perform(put("/api/admin/products/" + productId + "/skus/" + skuId)
                .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"specLabel\":\"超限\",\"spec\":{},\"priceCents\":10000000001,"
                                + "\"stock\":5,\"status\":\"ENABLED\",\"version\":0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(put("/api/admin/products/" + productId + "/skus/" + skuId)
                .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"specLabel\":\"超限\",\"spec\":{},\"priceCents\":1999,"
                                + "\"stock\":10000001,\"status\":\"ENABLED\",\"version\":0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    private long insertUser(String username, String email) {
        return insertUser(username, email, "USER");
    }

    private long insertUser(String username, String email, String role) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) VALUES (?, ?, 'test', '测试用户', ?, 'NORMAL', TRUE) RETURNING id",
                Long.class, username, email, role);
    }
}
