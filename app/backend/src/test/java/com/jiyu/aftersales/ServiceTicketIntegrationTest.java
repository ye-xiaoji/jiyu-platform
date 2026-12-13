package com.jiyu.aftersales;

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

/** 售后工单：确认后落单、本人隔离、管理端状态流转。 */
@AutoConfigureMockMvc
class ServiceTicketIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String userToken;
    private String otherToken;
    private String adminToken;
    private long productId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long userId = insertUser("ticket-user-" + suffix, "ticket-user-" + suffix + "@example.com");
        long otherId = insertUser("ticket-other-" + suffix, "ticket-other-" + suffix + "@example.com");
        long adminId = insertUser("ticket-admin-" + suffix, "ticket-admin-" + suffix + "@example.com", "ADMIN");
        userToken = jwtTokenProvider.createAccessToken(userId, "USER");
        otherToken = jwtTokenProvider.createAccessToken(otherId, "USER");
        adminToken = jwtTokenProvider.createAccessToken(adminId, "ADMIN");
        long categoryId = jdbcTemplate.queryForObject(
                "INSERT INTO product_category(name, sort, status) VALUES (?, 1, 'ENABLED') RETURNING id",
                Long.class, "工单分类-" + suffix);
        productId = jdbcTemplate.queryForObject(
                "INSERT INTO product(title, category_id, cover_url, sales, status) "
                        + "VALUES (?, ?, 'https://example.com/ticket.png', 0, 'ON_SALE') RETURNING id",
                Long.class, "工单商品-" + suffix, categoryId);
    }

    @Test
    void userCanCreateAndReadOwnTicketButNotOthers() throws Exception {
        String body = "{\"productId\":" + productId
                + ",\"symptom\":\"开机没反应\",\"errorCode\":\"0xA349\",\"summary\":\"排查后仍未解决\","
                + "\"sources\":[{\"type\":\"MANUAL\",\"title\":\"G1 手册\"}]}";
        String response = mockMvc.perform(post("/api/service-tickets")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.productTitle").value(org.hamcrest.Matchers.startsWith("工单商品-")))
                .andExpect(jsonPath("$.data.sources[0].title").value("G1 手册"))
                .andReturn().getResponse().getContentAsString();
        long id = JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();

        mockMvc.perform(get("/api/service-tickets").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get("/api/service-tickets/" + id).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SERVICE_TICKET_NOT_FOUND"));
    }

    @Test
    void adminCanListAndAdvanceStatusButUserCannotUseAdminEndpoint() throws Exception {
        String response = mockMvc.perform(post("/api/service-tickets")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + ",\"summary\":\"需要售后\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();

        mockMvc.perform(get("/api/admin/service-tickets").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/service-tickets").header("Authorization", "Bearer " + adminToken)
                        .param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userId").isNumber());
        mockMvc.perform(patch("/api/admin/service-tickets/" + id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\",\"adminNote\":\"已联系用户\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"))
                .andExpect(jsonPath("$.data.adminNote").value("已联系用户"));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM service_ticket WHERE id = ?", String.class, id)).isEqualTo("PROCESSING");
    }

    private long insertUser(String username, String email) {
        return insertUser(username, email, "USER");
    }

    private long insertUser(String username, String email, String role) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) "
                        + "VALUES (?, ?, 'test', '工单测试用户', ?, 'NORMAL', TRUE) RETURNING id",
                Long.class, username, email, role);
    }
}
