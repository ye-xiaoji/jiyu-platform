package com.jiyu.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jiyu.AbstractIntegrationTest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 内部只读工具接口：HMAC 鉴权、身份来源约束与响应契约。 */
@AutoConfigureMockMvc
class InternalToolIntegrationTest extends AbstractIntegrationTest {
    private static final String SECRET = "internal-tool-test-secret";
    private static final String PRODUCTS_SEARCH = "/internal/v1/tools/products/search";
    private static final String CART = "/internal/v1/tools/cart";
    private static final String ORDERS_RECENT = "/internal/v1/tools/orders/recent";
    private static final String ADMIN_OVERVIEW = "/internal/v1/tools/admin/overview";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("jiyu.internal.secret", () -> SECRET);
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private String keyword;
    private long userId;

    @BeforeEach
    void seed() {
        keyword = "内部工具" + UUID.randomUUID().toString().substring(0, 8);
        long categoryId = jdbc.queryForObject(
                "INSERT INTO product_category(name, sort, status) VALUES (?, 99, 'ENABLED') RETURNING id",
                Long.class, "工具测试分类");
        long productId = jdbc.queryForObject(
                "INSERT INTO product(title, brand, category_id, cover_url, description, status) "
                        + "VALUES (?, '机域', ?, '/tests/cover.png', '内部工具测试商品', 'ON_SALE') RETURNING id",
                Long.class, keyword + "机器人", categoryId);
        jdbc.update("INSERT INTO product_sku(product_id, spec_label, spec, price_cents, stock, status) "
                + "VALUES (?, '标准', '{}'::jsonb, 123400, 20, 'ENABLED')", productId);
        String username = "tool-" + UUID.randomUUID().toString().substring(0, 12);
        userId = jdbc.queryForObject(
                "INSERT INTO sys_user(username,email,password_hash,nickname,role,status,email_verified) "
                        + "VALUES (?, ?, 'unused-test-hash', 'tool-test', 'USER', 'NORMAL', TRUE) RETURNING id",
                Long.class, username, username + "@example.com");
    }

    @Test
    void signedSearchReturnsCandidateWithMinPrice() throws Exception {
        byte[] body = ("{\"query\":\"" + keyword + "\",\"limit\":5}").getBytes(StandardCharsets.UTF_8);
        mvc.perform(signed(post(PRODUCTS_SEARCH), "POST", PRODUCTS_SEARCH, body)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items[0].title").value(keyword + "机器人"))
                .andExpect(jsonPath("$.data.items[0].priceMinCents").value(123400));
    }

    @Test
    void unsignedRequestIsRejected() throws Exception {
        mvc.perform(post(PRODUCTS_SEARCH).contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INTERNAL_AUTH_FAILED"));
    }

    @Test
    void wrongSignatureIsRejected() throws Exception {
        byte[] body = "{\"query\":\"x\"}".getBytes(StandardCharsets.UTF_8);
        mvc.perform(post(PRODUCTS_SEARCH).contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("X-Internal-Timestamp", String.valueOf(Instant.now().getEpochSecond()))
                        .header("X-Internal-Signature", "0".repeat(64))
                        .header("X-User-Id", String.valueOf(userId)).header("X-Trace-Id", "trace-wrong"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTimestampIsRejected() throws Exception {
        byte[] body = "{\"query\":\"x\"}".getBytes(StandardCharsets.UTF_8);
        String timestamp = String.valueOf(Instant.now().getEpochSecond() - 3600);
        mvc.perform(post(PRODUCTS_SEARCH).contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("X-Internal-Timestamp", timestamp)
                        .header("X-Internal-Signature", hmacHex(timestamp + "\nPOST\n" + PRODUCTS_SEARCH + "\n"
                                + sha256Hex(body)))
                        .header("X-User-Id", String.valueOf(userId)).header("X-Trace-Id", "trace-expired"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bodyCarryingUserIdIsRejected() throws Exception {
        byte[] body = ("{\"query\":\"" + keyword + "\",\"userId\":999}").getBytes(StandardCharsets.UTF_8);
        mvc.perform(signed(post(PRODUCTS_SEARCH), "POST", PRODUCTS_SEARCH, body)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void cartUsesSignedUserOnly() throws Exception {
        mvc.perform(signed(get(CART), "GET", CART, new byte[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items").isArray());
    }

    @Test
    void recentOrdersUseSignedUserOnlyAndHideContactPii() throws Exception {
        String ownOrderNo = "JY" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String otherName = "other-" + UUID.randomUUID().toString().substring(0, 10);
        long otherUserId = jdbc.queryForObject(
                "INSERT INTO sys_user(username,email,password_hash,nickname,role,status,email_verified) "
                        + "VALUES (?, ?, 'unused-test-hash', 'other', 'USER', 'NORMAL', TRUE) RETURNING id",
                Long.class, otherName, otherName + "@example.com");
        jdbc.update("INSERT INTO orders(user_id, order_no, status, total_price_cents, contact_name, contact_email) "
                + "VALUES (?, ?, 'PAID', 1234, 'own-name', 'own@example.com')", userId, ownOrderNo);
        jdbc.update("INSERT INTO orders(user_id, order_no, status, total_price_cents, contact_name, contact_email) "
                        + "VALUES (?, ?, 'SHIPPED', 9999, 'other-name', 'other@example.com')",
                otherUserId, otherOrderNo());
        mvc.perform(signed(get(ORDERS_RECENT).param("limit", "5"), "GET", ORDERS_RECENT, new byte[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].orderNo").value(ownOrderNo))
                .andExpect(jsonPath("$.data.items[0].status").value("PAID"))
                .andExpect(jsonPath("$.data.items[0].totalPriceCents").value(1234))
                .andExpect(jsonPath("$.data.items[0].contactName").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].contactEmail").doesNotExist());
    }

    @Test
    void adminOverviewReturnsOnlyOverviewGroups() throws Exception {
        jdbc.update("UPDATE sys_user SET role = 'ADMIN' WHERE id = ?", userId);
        mvc.perform(signed(get(ADMIN_OVERVIEW), "GET", ADMIN_OVERVIEW, new byte[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.users.total").isNumber())
                .andExpect(jsonPath("$.data.orders.total").isNumber())
                .andExpect(jsonPath("$.data.products.onSale").isNumber())
                .andExpect(jsonPath("$.data.purchaseIntents.total").isNumber())
                .andExpect(jsonPath("$.data.content.postTotal").isNumber())
                .andExpect(jsonPath("$.data.ai.callTotal").isNumber());
    }

    @Test
    void userCannotReadAdminOverview() throws Exception {
        mvc.perform(signed(get(ADMIN_OVERVIEW), "GET", ADMIN_OVERVIEW, new byte[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void missingUserCannotReadAdminOverview() throws Exception {
        jdbc.update("DELETE FROM sys_user WHERE id = ?", userId);
        mvc.perform(signed(get(ADMIN_OVERVIEW), "GET", ADMIN_OVERVIEW, new byte[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void unsignedAdminOverviewIsRejected() throws Exception {
        mvc.perform(get(ADMIN_OVERVIEW))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INTERNAL_AUTH_FAILED"));
    }

    private static String otherOrderNo() {
        return "JY" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    private MockHttpServletRequestBuilder signed(MockHttpServletRequestBuilder builder, String method, String path,
            byte[] body) throws Exception {
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        return builder.header("X-Internal-Timestamp", timestamp)
                .header("X-Internal-Signature", hmacHex(timestamp + "\n" + method + "\n" + path + "\n" + sha256Hex(body)))
                .header("X-User-Id", String.valueOf(userId))
                .header("X-Trace-Id", "trace-internal-tool");
    }

    private static String sha256Hex(byte[] body) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body));
    }

    private static String hmacHex(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }
}
