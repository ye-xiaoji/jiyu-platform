package com.jiyu.cart;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
 * 购物车接口集成测试；商品数据独立插入，覆盖实时状态、数量边界和用户隔离。
 */
@AutoConfigureMockMvc
class CartIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String userToken;
    private String otherUserToken;
    private long availableSkuId;
    private long outOfStockSkuId;
    private long disabledSkuId;
    private long offShelfSkuId;
    private long highStockSkuId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long userId = insertUser("cart-user-" + suffix, "cart-user-" + suffix + "@example.com");
        long otherUserId = insertUser("cart-other-" + suffix, "cart-other-" + suffix + "@example.com");
        userToken = jwtTokenProvider.createAccessToken(userId, "USER");
        otherUserToken = jwtTokenProvider.createAccessToken(otherUserId, "USER");
        long categoryId = insertCategory("购物车分类-" + suffix);
        long productId = insertProduct("购物车商品-" + suffix, categoryId, "ON_SALE");
        long offShelfProductId = insertProduct("下架购物车商品-" + suffix, categoryId, "OFF_SHELF");
        availableSkuId = insertSku(productId, "标准版", 199900L, 5, "ENABLED");
        outOfStockSkuId = insertSku(productId, "无货版", 299900L, 0, "ENABLED");
        disabledSkuId = insertSku(productId, "禁用版", 399900L, 5, "DISABLED");
        offShelfSkuId = insertSku(offShelfProductId, "下架版", 499900L, 5, "ENABLED");
        highStockSkuId = insertSku(productId, "高库存版", 599900L, 200, "ENABLED");
    }

    @Test
    void addListUpdateRemoveAndClearShouldRespectAvailabilityAndQuantityLimits() throws Exception {
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + availableSkuId + ",\"quantity\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.count").value(2));
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + availableSkuId + ",\"quantity\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.count").value(5));
        mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + userToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].quantity").value(5))
                .andExpect(jsonPath("$.data.items[0].spec").isMap())
                .andExpect(jsonPath("$.data.items[0].spec.label").value("cart"))
                .andExpect(jsonPath("$.data.items[0].unitPriceCents").value(199900))
                .andExpect(jsonPath("$.data.items[0].state").value("AVAILABLE"))
                .andExpect(jsonPath("$.data.items[0].maxBuyQty").value(10))
                .andExpect(jsonPath("$.data.items[0].subtotalCents").value(999500))
                .andExpect(jsonPath("$.data.totalPriceCents").value(999500))
                .andExpect(jsonPath("$.data.items[0].stock").doesNotExist());
        org.assertj.core.api.Assertions.assertThat(jdbcTemplate.queryForObject(
                "SELECT stock FROM product_sku WHERE id = ?", Integer.class, availableSkuId)).isEqualTo(5);
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + availableSkuId + ",\"quantity\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
        mockMvc.perform(
                patch("/api/cart/items/" + itemIdFor(availableSkuId)).header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":4}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"));
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + outOfStockSkuId + ",\"quantity\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + disabledSkuId + ",\"quantity\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SKU_UNAVAILABLE"));
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + offShelfSkuId + ",\"quantity\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SKU_UNAVAILABLE"));
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + availableSkuId + ",\"quantity\":0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void listShouldKeepOutOfStockItemAndOperationsShouldNotCrossUsers() throws Exception {
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + otherUserToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + availableSkuId + ",\"quantity\":1}"))
                .andExpect(status().isOk());
        long otherItemId = itemIdForAsUser(availableSkuId, otherUserToken);
        mockMvc.perform(patch("/api/cart/items/" + otherItemId).header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":2}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("CART_ITEM_NOT_FOUND"));
        mockMvc.perform(delete("/api/cart/items/" + otherItemId).header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("CART_ITEM_NOT_FOUND"));
        jdbcTemplate.update(
                "INSERT INTO cart_item(user_id, sku_id, quantity) SELECT id, ?, 1 FROM sys_user WHERE username LIKE 'cart-user-%' ORDER BY id DESC LIMIT 1",
                outOfStockSkuId);
        mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + userToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].state").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.data.items[0].maxBuyQty").value(0))
                .andExpect(jsonPath("$.data.items[0].subtotalCents").value(0));
        mockMvc.perform(get("/api/cart")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
    }

    @Test
    void updatingHighStockCartItemStillHonorsNinetyNineItemLimit() throws Exception {
        mockMvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"skuId\":" + highStockSkuId
                        + ",\"quantity\":1}"))
                .andExpect(status().isOk());
        long itemId = itemIdFor(highStockSkuId);
        mockMvc.perform(patch("/api/cart/items/" + itemId).header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":100}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(patch("/api/cart/items/" + itemId).header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":99}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"));
    }

    private long itemIdFor(long skuId) {
        return jdbcTemplate.queryForObject(
                "SELECT c.id FROM cart_item c JOIN sys_user u ON u.id = c.user_id WHERE c.sku_id = ? AND u.username LIKE 'cart-user-%' ORDER BY c.id DESC LIMIT 1",
                Long.class, skuId);
    }

    private long itemIdForAsUser(long skuId, String token) {
        return jdbcTemplate.queryForObject(
                "SELECT c.id FROM cart_item c JOIN sys_user u ON u.id = c.user_id WHERE c.sku_id = ? AND u.id = ?",
                Long.class, skuId, userIdFromToken(token));
    }

    private long userIdFromToken(String token) {
        return Long.parseLong(jwtTokenProvider.parseAccessToken(token).getSubject());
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
        return jdbcTemplate.queryForObject(
                "INSERT INTO product(title, category_id, cover_url, images, params, status) VALUES (?, ?, 'https://example.com/cart.png', '[]'::jsonb, '{}'::jsonb, ?) RETURNING id",
                Long.class, title, categoryId, status);
    }

    private long insertSku(long productId, String specLabel, long priceCents, int stock, String status) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO product_sku(product_id, spec_label, spec, price_cents, stock, status) VALUES (?, ?, '{\"label\":\"cart\"}'::jsonb, ?, ?, ?) RETURNING id",
                Long.class, productId, specLabel, priceCents, stock, status);
    }
}
