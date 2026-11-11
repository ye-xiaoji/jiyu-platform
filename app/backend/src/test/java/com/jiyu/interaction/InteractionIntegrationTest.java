package com.jiyu.interaction;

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
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 点赞、收藏和个人中心接口集成测试；关系与计数直接核对测试库。
 */
@AutoConfigureMockMvc
class InteractionIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private long userId;
    private long otherId;
    private String userEmail;
    private String userToken;
    private String otherToken;
    private long productId;
    @Autowired
    private com.jiyu.community.mapper.PostMapper postMapper;
    @Autowired
    private com.jiyu.community.mapper.ArticleMapper articleMapper;

    @Test
    void interactionsShouldPreserveContentVersionAndAllowOldVersionSave() throws Exception {
        long postId = createPost(userToken, "version-test");
        long articleId = createArticle(userToken);
        var originalPost = postMapper.selectById(postId);
        var originalArticle = articleMapper.selectById(articleId);
        for (String type : java.util.List.of("POST", "ARTICLE")) {
            long id = type.equals("POST") ? postId : articleId;
            for (String operation : java.util.List.of("likes", "favorites")) {
                mockMvc.perform(post("/api/" + operation + "/toggle")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"" + type + "\",\"targetId\":" + id + "}"))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"));
            }
        }
        assertThat(postMapper.selectById(postId).getVersion()).isEqualTo(originalPost.getVersion());
        assertThat(articleMapper.selectById(articleId).getVersion()).isEqualTo(originalArticle.getVersion());
        // 保留旧版本的编辑对象仍能通过乐观锁保存，避免互动误伤编辑。
        var postEdit = new com.jiyu.community.entity.PostDO();
        postEdit.setId(postId);
        postEdit.setVersion(originalPost.getVersion());
        postEdit.setText("saved after interaction");
        var articleEdit = new com.jiyu.community.entity.ArticleDO();
        articleEdit.setId(articleId);
        articleEdit.setVersion(originalArticle.getVersion());
        articleEdit.setTitle("saved after interaction");
        assertThat(postMapper.updateById(postEdit)).isEqualTo(1);
        assertThat(articleMapper.updateById(articleEdit)).isEqualTo(1);
    }

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        userEmail = "interaction-user-" + suffix + "@example.com";
        userId = insertUser("interaction-user-" + suffix, userEmail);
        otherId = insertUser("interaction-other-" + suffix, "interaction-other-" + suffix + "@example.com");
        userToken = jwtTokenProvider.createAccessToken(userId, "USER");
        otherToken = jwtTokenProvider.createAccessToken(otherId, "USER");
        long categoryId = jdbcTemplate.queryForObject(
                "INSERT INTO product_category(name, sort, status) VALUES (?, 1, 'ENABLED') RETURNING id", Long.class,
                "互动分类-" + suffix);
        productId = jdbcTemplate.queryForObject(
                "INSERT INTO product(title, category_id, cover_url, status) VALUES (?, ?, ?, 'ON_SALE') RETURNING id",
                Long.class, "互动商品-" + suffix, categoryId, "https://example.com/product.png");
    }

    @Test
    void togglesAreCountedAndViewsExposeCurrentUserState() throws Exception {
        long postId = createPost(userToken, "互动动态");
        long articleId = createArticle(userToken);

        mockMvc.perform(post("/api/likes/toggle").header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(true)).andExpect(jsonPath("$.data.likeCount").value(1));
        mockMvc.perform(post("/api/likes/toggle").header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(false)).andExpect(jsonPath("$.data.likeCount").value(0));
        mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.favorited").value(true))
                .andExpect(jsonPath("$.data.favoriteCount").value(1));
        mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"PRODUCT\",\"targetId\":" + productId + "}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.favorited").value(true))
                .andExpect(jsonPath("$.data.favoriteCount").value(1));

        mockMvc.perform(get("/api/posts").header("Authorization", "Bearer " + userToken).param("authorId",
                String.valueOf(userId))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value(postId))
                .andExpect(jsonPath("$.data.items[0].favoriteCount").value(1))
                .andExpect(jsonPath("$.data.items[0].isFavorited").value(true))
                .andExpect(jsonPath("$.data.items[0].likeCount").value(0))
                .andExpect(jsonPath("$.data.items[0].isLiked").value(false));
        mockMvc.perform(get("/api/articles").header("Authorization", "Bearer " + userToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value(articleId))
                .andExpect(jsonPath("$.data.items[0].isLiked").value(false));
        mockMvc.perform(get("/api/posts")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].isLiked").value(false))
                .andExpect(jsonPath("$.data.items[0].isFavorited").value(false));
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + userToken).param("keyword", "互动商品-"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].favoriteCount").value(1))
                .andExpect(jsonPath("$.data.items[0].isFavorited").value(true));
    }

    @Test
    void techDirectionSupportsRosRos2Vocabulary() throws Exception {
        mockMvc.perform(patch("/api/me/profile").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"techDirection\":\"ROS_ROS2\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.techDirection").value("ROS_ROS2"));
        mockMvc.perform(get("/api/me/profile").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.techDirection").value("ROS_ROS2"));
    }

    @Test
    void meProfilePasswordFavoritesStatsAndCascadeAreIsolated() throws Exception {
        long postId = createPost(userToken, "我的动态");
        createPost(otherToken, "他人动态");
        long articleId = createArticle(userToken);
        mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}")).andExpect(status().isOk());
        mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"ARTICLE\",\"targetId\":" + articleId + "}")).andExpect(status().isOk());
        mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"PRODUCT\",\"targetId\":" + productId + "}")).andExpect(status().isOk());
        mockMvc.perform(post("/api/likes/toggle").header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":" + postId + "}")).andExpect(status().isOk());

        mockMvc.perform(get("/api/me/profile").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(userId))
                .andExpect(jsonPath("$.data.avatarUrl").value(org.hamcrest.Matchers.nullValue()));
        mockMvc.perform(patch("/api/me/profile").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"新昵称\",\"avatarUrl\":\"https://example.com/avatar.png\",\"bio\":\"个人简介\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.nickname").value("新昵称"))
                .andExpect(jsonPath("$.data.bio").value("个人简介"));
        mockMvc.perform(patch("/api/me/profile").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"techDirection\":\"HARDWARE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.techDirection").value("HARDWARE"));
        mockMvc.perform(patch("/api/me/profile").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"techDirection\":\"INVALID\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(patch("/api/me/profile").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"techDirection\":\"\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.techDirection").value(org.hamcrest.Matchers.nullValue()));
        mockMvc.perform(patch("/api/me/profile").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"仅改昵称\",\"avatarUrl\":\"\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.nickname").value("仅改昵称"))
                .andExpect(jsonPath("$.data.avatarUrl").value(""));
        mockMvc.perform(post("/api/me/password").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"oldPassword\":\"wrong\",\"newPassword\":\"NewPass123\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("CREDENTIALS_INVALID"));
        String loginResponse = mockMvc
                .perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + userEmail + "\",\"password\":\"OldPass123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String refreshToken = JsonMapper.builder().build().readTree(loginResponse).path("data").path("refreshToken")
                .asText();
        String rotatedResponse = mockMvc
                .perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK")).andReturn().getResponse()
                .getContentAsString();
        String rotatedRefreshToken = JsonMapper.builder().build().readTree(rotatedResponse).path("data")
                .path("refreshToken").asText();
        mockMvc.perform(post("/api/me/password").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"oldPassword\":\"OldPass123\",\"newPassword\":\"weak\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(post("/api/me/password").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"oldPassword\":\"OldPass123\",\"newPassword\":\"NewPass123\"}")).andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + rotatedRefreshToken + "\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
        mockMvc.perform(post("/api/me/password").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"oldPassword\":\"OldPass123\",\"newPassword\":\"Another123\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("CREDENTIALS_INVALID"));
        mockMvc.perform(get("/api/me/posts").header("Authorization", "Bearer " + userToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(postId));
        mockMvc.perform(get("/api/me/articles").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(articleId));
        mockMvc.perform(
                get("/api/me/favorites").header("Authorization", "Bearer " + userToken).param("targetType", "POST"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].targetType").value("POST"))
                .andExpect(jsonPath("$.data.items[0].targetId").value(postId));
        mockMvc.perform(
                get("/api/me/favorites").header("Authorization", "Bearer " + userToken).param("targetType", "PRODUCT"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].targetType").value("PRODUCT"))
                .andExpect(jsonPath("$.data.items[0].targetId").value(productId));
        mockMvc.perform(get("/api/me/stats").header("Authorization", "Bearer " + userToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.postCount").value(1)).andExpect(jsonPath("$.data.articleCount").value(1))
                .andExpect(jsonPath("$.data.favoriteCount").value(3))
                .andExpect(jsonPath("$.data.likeReceived").value(1));

        mockMvc.perform(delete("/api/posts/" + postId).header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM content_like WHERE target_type = 'POST' AND target_id = ?", Integer.class,
                postId)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM favorite WHERE target_type = 'POST' AND target_id = ?", Integer.class, postId))
                .isZero();
    }

    @Test
    void profileAcceptsInternalMediaAvatarButRejectsUnsafeOrOversizedUrls() throws Exception {
        mockMvc.perform(patch("/api/me/profile").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"媒体头像\",\"avatarUrl\":\"/api/media/1\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.avatarUrl").value("/api/media/1"));

        for (String avatarUrl : new String[] { "javascript:alert(1)", "//evil.com/x", "x".repeat(513) }) {
            mockMvc.perform(patch("/api/me/profile").header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"nickname\":\"媒体头像\",\"avatarUrl\":\"" + avatarUrl + "\"}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Test
    void interactionAndMeEndpointsRequireAuthenticationAndValidateTargets() throws Exception {
        mockMvc.perform(post("/api/likes/toggle").contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":1}")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"targetType\":\"PRODUCT\",\"targetId\":999999999}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        mockMvc.perform(post("/api/likes/toggle").header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"targetType\":\"INVALID\",\"targetId\":1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/me/profile")).andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentTogglesShouldPreserveEveryTransitionAndCounterForPostsAndArticles() throws Exception {
        long postId = createPost(userToken, "并发切换动态");
        long articleId = createArticle(userToken);
        for (String type : new String[] { "POST", "ARTICLE" }) {
            long targetId = type.equals("POST") ? postId : articleId;
            String table = type.equals("POST") ? "post" : "article";
            for (String kind : new String[] { "likes", "favorites" }) {
                String relation = kind.equals("likes") ? "content_like" : "favorite";
                String countColumn = kind.equals("likes") ? "like_count" : "favorite_count";
                for (int requests : new int[] { 32, 33 }) {
                    var pool = Executors.newFixedThreadPool(requests);
                    var ready = new CountDownLatch(requests);
                    var start = new CountDownLatch(1);
                    var futures = new ArrayList<Future<Void>>();
                    try {
                        for (int i = 0; i < requests; i++) {
                            futures.add(pool.submit(() -> {
                                ready.countDown();
                                assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                                mockMvc.perform(
                                        post("/api/" + kind + "/toggle").header("Authorization", "Bearer " + userToken)
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content("{\"targetType\":\"" + type + "\",\"targetId\":" + targetId
                                                        + "}"))
                                        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"));
                                return null;
                            }));
                        }
                        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
                        start.countDown();
                        for (Future<Void> future : futures)
                            future.get(30, TimeUnit.SECONDS);
                    } finally {
                        start.countDown();
                        pool.shutdownNow();
                        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
                    }
                    int expected = requests % 2;
                    assertThat(jdbcTemplate.queryForObject(
                            "SELECT count(*) FROM " + relation + " WHERE user_id=? AND target_type=? AND target_id=?",
                            Integer.class, userId, type, targetId)).isEqualTo(expected);
                    assertThat(jdbcTemplate.queryForObject("SELECT " + countColumn + " FROM " + table + " WHERE id=?",
                            Integer.class, targetId)).isEqualTo(expected);
                }
            }
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentAndSequentialProductFavoritesShouldPreserveEveryTransitionAndCounter() throws Exception {
        for (int requests : new int[] { 32, 33 }) {
            var pool = Executors.newFixedThreadPool(requests);
            var ready = new CountDownLatch(requests);
            var start = new CountDownLatch(1);
            var futures = new ArrayList<Future<Void>>();
            try {
                for (int i = 0; i < requests; i++) {
                    futures.add(pool.submit(() -> {
                        ready.countDown();
                        assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                        mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"targetType\":\"PRODUCT\",\"targetId\":" + productId + "}"))
                                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"));
                        return null;
                    }));
                }
                assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
                start.countDown();
                for (Future<Void> future : futures)
                    future.get(30, TimeUnit.SECONDS);
            } finally {
                start.countDown();
                pool.shutdownNow();
                assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
            }
            assertProductFavoriteState(requests % 2);
        }
        // 33 次并发后的终态为 1，继续两次串行切换应为 0、1。
        for (int expected : new int[] { 0, 1 }) {
            mockMvc.perform(post("/api/favorites/toggle").header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"targetType\":\"PRODUCT\",\"targetId\":" + productId + "}")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("OK"))
                    .andExpect(jsonPath("$.data.favorited").value(expected == 1))
                    .andExpect(jsonPath("$.data.favoriteCount").value(expected));
            assertProductFavoriteState(expected);
        }
    }

    private void assertProductFavoriteState(int expected) {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM favorite WHERE target_type='PRODUCT' AND target_id=?", Integer.class, productId))
                .isEqualTo(expected);
        assertThat(
                jdbcTemplate.queryForObject("SELECT favorite_count FROM product WHERE id=?", Integer.class, productId))
                .isEqualTo(expected);
    }

    /**
     * 并发测试不使用线程绑定的测试事务，已提交夹具必须显式清理；其他测试仍自动回滚。
     */
    @AfterEach
    void clearCommittedConcurrentFixture() {
        if (TestTransaction.isActive())
            return;
        var categories = jdbcTemplate.queryForList("SELECT category_id FROM product WHERE id=?", Long.class, productId);
        jdbcTemplate.update("DELETE FROM content_like WHERE user_id IN (?, ?)", userId, otherId);
        jdbcTemplate.update("DELETE FROM favorite WHERE user_id IN (?, ?)", userId, otherId);
        jdbcTemplate.update("DELETE FROM comment WHERE user_id IN (?, ?)", userId, otherId);
        jdbcTemplate.update("DELETE FROM post WHERE user_id IN (?, ?)", userId, otherId);
        jdbcTemplate.update("DELETE FROM article WHERE user_id IN (?, ?)", userId, otherId);
        jdbcTemplate.update("DELETE FROM product WHERE id=?", productId);
        for (Long category : categories) {
            jdbcTemplate.update("DELETE FROM product_category WHERE id=?", category);
        }
        jdbcTemplate.update("DELETE FROM sys_user WHERE id IN (?, ?)", userId, otherId);
    }

    private long createPost(String token, String text) throws Exception {
        String response = mockMvc
                .perform(post("/api/posts").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"DEVLOG\",\"text\":\"" + text + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
    }

    private long createArticle(String token) throws Exception {
        String response = mockMvc
                .perform(post("/api/articles").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"SOFTWARE\",\"title\":\"互动文章\",\"content\":\"正文\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
    }

    private long insertUser(String username, String email) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) "
                        + "VALUES (?, ?, ?, '互动用户', 'USER', 'NORMAL', TRUE) RETURNING id",
                Long.class, username, email, passwordEncoder.encode("OldPass123"));
    }
}
