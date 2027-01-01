package com.jiyu.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.json.JsonMapper;
import com.jiyu.AbstractIntegrationTest;
import com.jiyu.common.security.JwtTokenProvider;
import com.jiyu.media.mapper.MediaFileMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 本地媒体上传与公开读取回归；物理文件只写入 JUnit 临时目录。
 */
@AutoConfigureMockMvc
class MediaIntegrationTest extends AbstractIntegrationTest {
    private static final byte[] ONE_PIXEL_PNG = Base64.getDecoder()
            .decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
    private static final byte[] MINIMAL_MP4 = new byte[] { 0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm', 0, 0, 0,
            0, 'i', 's', 'o', 'm', 0, 0, 0, 1 };

    @TempDir
    static Path mediaRoot;

    @DynamicPropertySource
    static void mediaProperties(DynamicPropertyRegistry registry) {
        registry.add("jiyu.media.root", () -> mediaRoot.toString());
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired
    private com.jiyu.media.service.MediaService mediaService;
    @Autowired
    private MediaFileMapper mediaFileMapper;
    @Autowired
    private com.jiyu.media.service.MediaReferenceService references;
    private String token;
    private long userId;
    private String username;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        username = "media-" + suffix;
        userId = jdbc.queryForObject(
                "INSERT INTO sys_user (username,email,password_hash,nickname,role,status,email_verified,must_change_password,version,created_at,updated_at) "
                        + "VALUES (?,?,?,?, 'USER','NORMAL',true,false,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP) RETURNING id",
                Long.class, username, username + "@example.com", "hash", "媒体用户");
        token = jwtTokenProvider.createAccessToken(userId, "USER");
    }

    @AfterEach
    void cleanCommittedGcFixtures() {
        if (!TestTransaction.isActive()) {
            jdbc.update("DELETE FROM media_file WHERE owner_id = ?", userId);
            jdbc.update("DELETE FROM sys_user WHERE id = ?", userId);
        }
    }

    @Test
    void uploadImageStoresMetadataAndPublicReadReturnsSameBytes() throws Exception {
        MvcResult result = mockMvc
                .perform(multipart("/api/media")
                        .file(new MockMultipartFile("file", "anything.png", "text/plain", ONE_PIXEL_PNG))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.mediaType").value("IMAGE"))
                .andExpect(jsonPath("$.data.mimeType").value("image/png")).andReturn();
        long id = JsonMapper.builder().build().readTree(result.getResponse().getContentAsString()).path("data")
                .path("id").asLong();
        try (var paths = Files.list(mediaRoot)) {
            assertThat(paths.findAny()).isPresent();
        }
        assertThat(mockMvc.perform(get("/api/media/" + id)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsByteArray()).containsExactly(ONE_PIXEL_PNG);
        assertThat(jdbc.queryForObject("SELECT storage_key FROM media_file WHERE id = ?", String.class, id))
                .startsWith("common/");
    }

    @Test
    void uploadScenePrefixesStorageKeyAndRejectsUnknownScene() throws Exception {
        MvcResult result = mockMvc
                .perform(multipart("/api/media")
                        .file(new MockMultipartFile("file", "product.png", "image/png", ONE_PIXEL_PNG))
                        .param("scene", "product")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK")).andReturn();
        long id = JsonMapper.builder().build().readTree(result.getResponse().getContentAsString()).path("data")
                .path("id").asLong();
        assertThat(jdbc.queryForObject("SELECT storage_key FROM media_file WHERE id = ?", String.class, id))
                .startsWith("product/");
        mockMvc.perform(multipart("/api/media")
                .file(new MockMultipartFile("file", "invalid.png", "image/png", ONE_PIXEL_PNG))
                .param("scene", "../escape")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void fakeImageExtensionIsRejectedAndNoFileRemains() throws Exception {
        mockMvc.perform(multipart("/api/media")
                .file(new MockMultipartFile("file", "fake.jpg", "image/jpeg", "not an image".getBytes()))
                .header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MEDIA_INVALID_IMAGE"));
        try (var files = Files.list(mediaRoot)) {
            assertThat(files).noneMatch(path -> path.getFileName().toString().startsWith(".upload-"));
        }
    }

    @Test
    void commonImageFormatsAreAcceptedByContentSniffing() throws Exception {
        for (String format : new String[] { "jpg", "png", "gif" }) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            assertThat(javax.imageio.ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), format, output))
                    .isTrue();
            mockMvc.perform(multipart("/api/media").file(
                    new MockMultipartFile("file", "image." + format, "application/octet-stream", output.toByteArray()))
                    .header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("OK")).andExpect(
                            jsonPath("$.data.mimeType").value(format.equals("jpg") ? "image/jpeg" : "image/" + format));
        }
        byte[] webp = new byte[30];
        webp[0] = 'R';
        webp[1] = 'I';
        webp[2] = 'F';
        webp[3] = 'F';
        webp[8] = 'W';
        webp[9] = 'E';
        webp[10] = 'B';
        webp[11] = 'P';
        webp[12] = 'V';
        webp[13] = 'P';
        webp[14] = '8';
        webp[15] = 'X';
        mockMvc.perform(multipart("/api/media")
                .file(new MockMultipartFile("file", "image.webp", "application/octet-stream", webp))
                .header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK")).andExpect(jsonPath("$.data.mimeType").value("image/webp"));
    }

    @Test
    void publicReadIsOpenButUploadRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/media/999999")).andExpect(status().isOk());
        mockMvc.perform(
                multipart("/api/media").file(new MockMultipartFile("file", "a.png", "image/png", ONE_PIXEL_PNG)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void videoSupportsRangeRead() throws Exception {
        String response = mockMvc
                .perform(multipart("/api/media")
                        .file(new MockMultipartFile("file", "clip.mp4", "application/octet-stream", MINIMAL_MP4))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK")).andReturn().getResponse()
                .getContentAsString();
        long id = JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
        mockMvc.perform(get("/api/media/" + id).header("Range", "bytes=0-2")).andExpect(status().isPartialContent())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Range", "bytes 0-2/24"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Length", "3"));
    }

    @Test
    void oversizeImageAndVideoReturnBusinessCodeWithoutResidualFiles() throws Exception {
        long filesBefore = regularFileCount();
        mockMvc.perform(multipart("/api/media")
                .file(new MockMultipartFile("file", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]))
                .header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MEDIA_TOO_LARGE"));
        assertThat(regularFileCount()).isEqualTo(filesBefore);

        byte[] largeVideo = new byte[50 * 1024 * 1024 + 1];
        System.arraycopy(MINIMAL_MP4, 0, largeVideo, 0, MINIMAL_MP4.length);
        mockMvc.perform(
                multipart("/api/media").file(new MockMultipartFile("file", "large.mp4", "video/mp4", largeVideo))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("MEDIA_TOO_LARGE"));
        assertThat(regularFileCount()).isEqualTo(filesBefore);
    }

    @Test
    void emptyFileReturnsDedicatedBusinessCodeWithoutResidualFiles() throws Exception {
        long filesBefore = regularFileCount();
        mockMvc.perform(
                multipart("/api/media").file(new MockMultipartFile("file", "empty.png", "image/png", new byte[0]))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("MEDIA_EMPTY_FILE"));
        assertThat(regularFileCount()).isEqualTo(filesBefore);
    }

    @Test
    void malformedAndMultiRangeHeadersReturn416InsteadOf500() throws Exception {
        long id = uploadMinimalVideo();
        for (String range : List.of("bytes=abc", "bytes=999999-", "bytes=0-1,2-3")) {
            mockMvc.perform(get("/api/media/" + id).header("Range", range))
                    .andExpect(status().isRequestedRangeNotSatisfiable())
                    .andExpect(MockMvcResultMatchers.header().string("Content-Range", "bytes */" + MINIMAL_MP4.length));
        }
    }

    @Test
    void referenceIdsUseNumericBoundariesInBothDirectionsAndAdminListsDetails() throws Exception {
        Path media2 = writeMedia(2L, "media/reference-2.png");
        Path media26 = writeMedia(26L, "media/reference-26.png");
        insertMedia(2L, "media/reference-2.png", Timestamp.from(java.time.Instant.now()));
        insertMedia(26L, "media/reference-26.png", Timestamp.from(java.time.Instant.now()));
        long postId = insertPost("[\"/api/media/26\"]", "引用 26");

        assertThat(mediaServiceReferenceCount(2L)).isZero();
        assertThat(mediaServiceReferenceCount(26L)).isEqualTo(1);
        mockMvc.perform(get("/api/admin/media?page=1&size=20").header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].ownerUsername").value(username))
                .andExpect(jsonPath("$.data.items[0].references[0].type").value("POST"))
                .andExpect(jsonPath("$.data.items[0].references[0].targetId").value(postId)).andExpect(
                        jsonPath("$.data.items[0].references[0].url").value("http://localhost:5173/posts/" + postId));
        mockMvc.perform(delete("/api/media/2").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));
        assertThat(media2).doesNotExist();
        assertThat(media26).exists();

        jdbc.update("UPDATE media_file SET deleted_at = NULL WHERE id = 2");
        Files.createDirectories(media2.getParent());
        Files.write(media2, ONE_PIXEL_PNG);
        jdbc.update("UPDATE post SET images = ?::jsonb WHERE text = ?", "[\"/api/media/2\"]", "引用 26");
        syncPost(postId);
        assertThat(mediaServiceReferenceCount(2L)).isEqualTo(1);
        assertThat(mediaServiceReferenceCount(26L)).isZero();
    }

    @Test
    void adminArticleReferenceUrlIsAbsoluteAndTargetsWebArticleRoute() throws Exception {
        writeMedia(401L, "media/article-reference.png");
        insertMedia(401L, "media/article-reference.png", Timestamp.from(java.time.Instant.now()));
        long articleId = insertArticle("管理端引用文章", "/api/media/401");

        mockMvc.perform(get("/api/admin/media?page=1&size=20").header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].references[0].type").value("ARTICLE"))
                .andExpect(jsonPath("$.data.items[0].references[0].targetId").value(articleId))
                .andExpect(jsonPath("$.data.items[0].references[0].title").value("管理端引用文章"))
                .andExpect(jsonPath("$.data.items[0].references[0].url")
                        .value("http://localhost:5173/articles/" + articleId));
    }

    @Test
    void referencedMediaCannotBeDeleted() throws Exception {
        Path file = writeMedia(126L, "media/referenced.png");
        insertMedia(126L, "media/referenced.png", Timestamp.from(java.time.Instant.now()));
        insertPost("[\"/api/media/126\"]", "被引用");
        mockMvc.perform(delete("/api/media/126").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MEDIA_IN_USE"));
        assertThat(file).exists();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void orphanCleanupHonorsGracePeriodAndIsIdempotent() throws Exception {
        Path fresh = writeMedia(201L, "media/fresh.png");
        Path old = writeMedia(202L, "media/old.png");
        insertMedia(201L, "media/fresh.png", Timestamp.from(java.time.Instant.now()));
        insertMedia(202L, "media/old.png",
                Timestamp.from(java.time.Instant.now().minus(java.time.Duration.ofHours(25))));
        assertThat(mediaService.orphanCount()).isEqualTo(2);
        assertThat(mediaService.cleanupOrphans()).isEqualTo(1);
        assertThat(mediaService.orphanCount()).isEqualTo(1);
        assertThat(old).doesNotExist();
        assertThat(fresh).exists();
        assertThat(mediaService.cleanupOrphans()).isZero();
        Files.deleteIfExists(fresh);
    }

    @Test
    void staleOrphanCandidatesWithNewReferencesCannotBeSoftDeleted() throws Exception {
        Timestamp old = Timestamp.from(java.time.Instant.now().minus(java.time.Duration.ofHours(25)));
        for (long id = 401; id <= 405; id++) {
            insertMedia(id, "media/protected-" + id + ".png", old);
            writeMedia(id, "media/protected-" + id + ".png");
        }
        var candidates = mediaFileMapper.selectActive();
        assertThat(candidates).extracting("id").contains(401L, 402L, 403L, 404L, 405L);
        long imagePost = insertPost("[\"/api/media/401\"]", "新增图片引用");
        jdbc.update("UPDATE post SET visibility_status = 'HIDDEN' WHERE id = ?", imagePost);
        long videoPost = insertPost("[]", "新增视频引用");
        jdbc.update("UPDATE post SET video_url = '/api/media/402' WHERE id = ?", videoPost);
        syncPost(videoPost);
        long cover = insertArticle("新增封面引用", "body");
        jdbc.update("UPDATE article SET cover_url = '/api/media/403' WHERE id = ?", cover);
        syncArticle(cover);
        insertArticle("新增正文引用", "![图片](/api/media/404)");
        jdbc.update("UPDATE sys_user SET avatar_url = '/api/media/405' WHERE id = ?", userId);
        references.syncUserAvatar(userId, "/api/media/405");
        for (long id = 401; id <= 405; id++) {
            assertThat(mediaFileMapper.softDeleteIfOrphan(id)).isZero();
            assertThat(mediaFileMapper.selectActiveById(id)).isNotNull();
            assertThat(mediaRoot.resolve("media/protected-" + id + ".png")).exists();
        }
        insertMedia(406L, "media/boundary.png", old);
        insertPost("[\"/api/media/4060\"]", "数字边界不构成引用");
        assertThat(mediaFileMapper.softDeleteIfOrphan(406L)).isEqualTo(1);
        assertThat(mediaFileMapper.softDeleteIfOrphan(406L)).isZero();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failedPhysicalGcDeletionLeavesCommittedSoftDeleteAndDocumentedDiskResidual() throws Exception {
        Path directory = mediaRoot.resolve("media/not-empty");
        Files.createDirectories(directory);
        Path retainedFile = Files.write(directory.resolve("retained.png"), ONE_PIXEL_PNG);
        insertMedia(501L, "media/not-empty",
                Timestamp.from(java.time.Instant.now().minus(java.time.Duration.ofHours(25))));
        try {
            assertThat(mediaService.cleanupOrphans()).isEqualTo(1);
            assertThat(
                    jdbc.queryForObject("SELECT deleted_at IS NOT NULL FROM media_file WHERE id = 501", Boolean.class))
                    .isTrue();
            assertThat(retainedFile).exists();
            assertThat(mediaService.cleanupOrphans()).isZero();
        } finally {
            Files.deleteIfExists(retainedFile);
            Files.deleteIfExists(directory);
        }
    }

    @Test
    void pathTraversalStorageKeyCannotReadOutsideMediaRoot() throws Exception {
        insertMedia(301L, "../outside/secret.txt", Timestamp.from(java.time.Instant.now()));
        mockMvc.perform(get("/api/media/301")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MEDIA_NOT_FOUND"));
    }

    private long uploadMinimalVideo() throws Exception {
        String response = mockMvc
                .perform(multipart("/api/media")
                        .file(new MockMultipartFile("file", "range.mp4", "video/mp4", MINIMAL_MP4))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK")).andReturn().getResponse()
                .getContentAsString();
        return JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
    }

    @Test
    void activeMediaWithSameCreatedAtSortsByIdDescending() {
        Timestamp createdAt = Timestamp.valueOf("2026-01-01 00:00:00");
        long first = jdbc.queryForObject("SELECT nextval(pg_get_serial_sequence('media_file', 'id'))", Long.class);
        long second = jdbc.queryForObject("SELECT nextval(pg_get_serial_sequence('media_file', 'id'))", Long.class);
        long lower = Math.min(first, second);
        long higher = Math.max(first, second);
        insertMedia(lower, "stable-sort-lower.png", createdAt);
        insertMedia(higher, "stable-sort-higher.png", createdAt);

        assertThat(mediaFileMapper.selectActive().stream()
                .map(com.jiyu.media.entity.MediaFileDO::getId)
                .filter(id -> id == lower || id == higher).toList())
                .containsExactly(higher, lower);
    }

    @Test
    void adminPaginationFiltersBeforeLimitAndCountsAllMatchingRows() throws Exception {
        java.time.Instant base = java.time.Instant.parse("2025-01-01T00:00:00Z");
        for (long id = 8001; id <= 8008; id++) {
            insertMedia(id, "page-" + id + ".png", Timestamp.from(base.plusSeconds((id - 8001) / 2)));
            if (id % 2 == 0)
                jdbc.update("UPDATE media_file SET media_type = 'VIDEO' WHERE id = ?", id);
        }
        // 五种字段均参与引用判断，隐藏内容也构成引用；80060 不得误认作 8006。
        long post = insertPost("[\"/api/media/8001\"]", "分页引用");
        jdbc.update("UPDATE post SET video_url = '/api/media/8002', visibility_status = 'HIDDEN' WHERE id = ?", post);
        syncPost(post);
        long article = insertArticle("分页引用", "![图片](/api/media/8003)");
        jdbc.update("UPDATE article SET cover_url = '/api/media/8004' WHERE id = ?", article);
        jdbc.update("UPDATE sys_user SET avatar_url = '/api/media/8005' WHERE id = ?", userId);
        syncArticle(article);
        references.syncUserAvatar(userId, "/api/media/8005");
        insertPost("[\"/api/media/80060\"]", "引用边界测试");
        insertMedia(8009, "deleted.png", Timestamp.from(base));
        jdbc.update("UPDATE media_file SET deleted_at = CURRENT_TIMESTAMP WHERE id = 8009");
        java.util.List<Long> all = java.util.stream.LongStream.rangeClosed(8001, 8008).boxed().toList();
        for (String type : new String[] { "", "IMAGE", "VIDEO" }) {
            for (String orphan : new String[] { "", "true", "false" }) {
                for (String sort : new String[] { "", "created_asc", "unknown" }) {
                    var expected = all.stream()
                            .filter(id -> type.isEmpty() || (type.equals("VIDEO") == (id % 2 == 0)))
                            .filter(id -> orphan.isEmpty() || (Boolean.parseBoolean(orphan) == (id >= 8006)))
                            .sorted(sort.equals("created_asc") ? java.util.Comparator.naturalOrder()
                                    : java.util.Comparator.reverseOrder()).toList();
                    for (int size : new int[] { 2, 3 }) {
                        for (int page : new int[] { 1, 2, 9 }) {
                            String response = mockMvc.perform(get("/api/admin/media")
                                    .param("page", String.valueOf(page)).param("size", String.valueOf(size))
                                    .param("type", type).param("orphan", orphan).param("sort", sort)
                                    .header("Authorization", "Bearer " + adminToken()))
                                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"))
                                    .andExpect(jsonPath("$.data.total").value(expected.size()))
                                    .andReturn().getResponse().getContentAsString();
                            var items = JsonMapper.builder().build().readTree(response).path("data").path("items");
                            java.util.List<Long> actual = new java.util.ArrayList<>();
                            for (var item : items) {
                                long id = item.path("media").path("id").asLong();
                                actual.add(id);
                                assertThat(item.path("orphan").asBoolean()).isEqualTo(id >= 8006);
                                assertThat(item.path("ownerUsername").asText()).isEqualTo(username);
                            }
                            assertThat(actual).containsExactlyElementsOf(expected.stream()
                                    .skip((long) (page - 1) * size).limit(size).toList());
                        }
                    }
                }
            }
        }
        assertThat(mediaService.orphanCount()).isEqualTo(mediaFileMapper.countAdmin(null, true)).isEqualTo(3);
    }

    @Test
    void gcCandidatesUseStrictCutoffAndSameReferencePredicates() {
        java.time.Instant cutoff = java.time.Instant.parse("2025-01-02T00:00:00Z");
        for (long id = 8101; id <= 8104; id++)
            insertMedia(id, "cutoff-" + id + ".png", Timestamp.from(cutoff.minusSeconds(1)));
        jdbc.update("UPDATE media_file SET created_at = ? WHERE id = 8102", Timestamp.from(cutoff));
        jdbc.update("UPDATE media_file SET created_at = ? WHERE id = 8103", Timestamp.from(cutoff.plusSeconds(1)));
        insertPost("[\"/api/media/8104\"]", "引用边界测试");
        assertThat(mediaFileMapper.selectOrphansBefore(cutoff))
                .extracting(com.jiyu.media.entity.MediaFileDO::getId).containsExactly(8101L);
    }

    @Test
    void apiWritesReplaceReferencesAndDeletesClearThem() throws Exception {
        insertMedia(8006L, "api-old.png", Timestamp.from(java.time.Instant.now()));
        insertMedia(80060L, "api-new.png", Timestamp.from(java.time.Instant.now()));
        long post = writeContent("/api/posts", "POST",
                "{\"type\":\"DEVLOG\",\"text\":\"引用测试\",\"images\":[\"/api/media/8006\",\"/api/media/8006\"]}");
        assertThat(mediaServiceReferenceCount(8006L)).isEqualTo(1);
        writeContent("/api/posts/" + post, "PUT",
                "{\"type\":\"DEVLOG\",\"text\":\"引用测试\",\"images\":[\"/api/media/80060\"]}");
        assertThat(mediaServiceReferenceCount(8006L)).isZero();
        assertThat(mediaServiceReferenceCount(80060L)).isEqualTo(1);
        jdbc.update("UPDATE post SET visibility_status = 'HIDDEN' WHERE id = ?", post);
        assertThat(mediaFileMapper.countAdmin(null, false)).isEqualTo(1);
        mockMvc.perform(delete("/api/admin/content/posts/" + post).header("Authorization", "Bearer " + adminToken()))
                .andExpect(jsonPath("$.code").value("OK"));
        assertThat(mediaServiceReferenceCount(80060L)).isZero();
        long article = writeContent("/api/articles", "POST",
                "{\"category\":\"SOFTWARE\",\"title\":\"引用测试\",\"content\":\"![图](/api/media/8006)\",\"coverUrl\":\"/api/media/8006\"}");
        assertThat(mediaServiceReferenceCount(8006L)).isEqualTo(1);
        writeContent("/api/articles/" + article, "PUT",
                "{\"category\":\"SOFTWARE\",\"title\":\"引用测试\",\"content\":\"/api/media/80060\"}");
        assertThat(mediaServiceReferenceCount(8006L)).isZero();
        assertThat(mediaServiceReferenceCount(80060L)).isEqualTo(1);
        mockMvc.perform(delete("/api/articles/" + article).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value("OK"));
        assertThat(mediaServiceReferenceCount(80060L)).isZero();
        assertThat(mediaFileMapper.countAdmin(null, true)).isEqualTo(2);
    }

    private long writeContent(String path, String method, String body) throws Exception {
        var result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .request(org.springframework.http.HttpMethod.valueOf(method), path)
                .contentType("application/json").content(body).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"))
                .andReturn().getResponse().getContentAsString();
        return JsonMapper.builder().build().readTree(result).path("data").path("id").asLong();
    }

    @Test
    void migrationBackfillMatchesHistoricalPredicatesIncludingDeletedAndHidden() throws Exception {
        insertMedia(8201L, "backfill.png", Timestamp.from(java.time.Instant.now()));
        jdbc.update("UPDATE media_file SET deleted_at = CURRENT_TIMESTAMP WHERE id = 8201");
        long post = insertPost("[\"/api/media/8201\",\"/api/media/8201\"]", "回填测试");
        jdbc.update("UPDATE post SET visibility_status = 'HIDDEN' WHERE id = ?", post);
        long article = insertArticle("回填测试", "/api/media/8201 /api/media/82010");
        references.clear("POST", post);
        references.clear("ARTICLE", article);
        var resource = new org.springframework.core.io.ClassPathResource("db/migration/V27__create_media_reference.sql");
        String migration = resource.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        jdbc.execute(migration.substring(migration.indexOf("INSERT INTO media_reference")));
        assertThat(mediaServiceReferenceCount(8201L)).isEqualTo(2);
        assertThat(mediaServiceReferenceCount(82010L)).isZero();
        // 重放回填不重复插入；展示只 INNER JOIN 实际存在目标。
        jdbc.execute(migration.substring(migration.indexOf("INSERT INTO media_reference")));
        assertThat(mediaServiceReferenceCount(8201L)).isEqualTo(2);
    }

    @Test
    void danglingTargetsAreNotDisplayedButRemainProtectedByTable() throws Exception {
        insertMedia(8301L, "dangling.png", Timestamp.from(java.time.Instant.now()));
        jdbc.update("INSERT INTO media_reference (media_id,target_type,target_id) VALUES (8301,'POST',-1)");
        mockMvc.perform(get("/api/admin/media").param("orphan", "false")
                .header("Authorization", "Bearer " + adminToken()))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].orphan").value(false))
                .andExpect(jsonPath("$.data.items[0].referenceCount").value(1))
                .andExpect(jsonPath("$.data.items[0].references").isEmpty());
        assertThat(mediaFileMapper.softDeleteIfOrphan(8301L)).isZero();
    }

    @Test
    void profileApiMaintainsAvatarReferencesAndNullKeepsExistingAvatar() throws Exception {
        insertMedia(8401L, "avatar.png", Timestamp.from(java.time.Instant.now()));
        for (String body : List.of("{\"avatarUrl\":\"/api/media/8401\"}", "{\"bio\":\"简介\"}")) {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/me/profile")
                    .contentType("application/json").content(body).header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"));
            assertThat(mediaServiceReferenceCount(8401L)).isEqualTo(1);
        }
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/me/profile")
                .contentType("application/json").content("{\"avatarUrl\":\"\"}").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value("OK"));
        assertThat(mediaServiceReferenceCount(8401L)).isZero();
    }

    private void insertMedia(long id, String storageKey, Timestamp createdAt) {
        jdbc.update(
                "INSERT INTO media_file (id, owner_id, media_type, storage_key, original_name, mime_type, size_bytes, width, height, version, created_at, updated_at) OVERRIDING SYSTEM VALUE VALUES (?, ?, 'IMAGE', ?, 'fixture.png', 'image/png', ?, 1, 1, 0, ?, ?)",
                id, userId, storageKey, (long) ONE_PIXEL_PNG.length, createdAt, createdAt);
    }

    private Path writeMedia(long id, String storageKey) throws Exception {
        Path path = mediaRoot.resolve(storageKey);
        Files.createDirectories(path.getParent());
        Files.write(path, ONE_PIXEL_PNG);
        return path;
    }

    private long insertPost(String images, String text) {
        long id = jdbc.queryForObject(
                "INSERT INTO post (user_id, type, text, images, version, created_at, updated_at) VALUES (?, 'DEVLOG', ?, ?::jsonb, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                Long.class, userId, text, images);
        syncPost(id);
        return id;
    }

    private long insertArticle(String title, String content) {
        long id = jdbc.queryForObject(
                "INSERT INTO article (user_id, category, title, summary, content, visibility_status) VALUES (?, 'SOFTWARE', ?, '媒体引用测试', ?, 'VISIBLE') RETURNING id",
                Long.class, userId, title, content);
        syncArticle(id);
        return id;
    }

    private void syncPost(long id) {
        var row = jdbc.queryForMap("SELECT images::text AS images, video_url FROM post WHERE id = ?", id);
        try {
            references.syncPost(id, JsonMapper.builder().build().readValue((String) row.get("images"),
                    new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}), (String) row.get("video_url"));
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private void syncArticle(long id) {
        var row = jdbc.queryForMap("SELECT cover_url, content FROM article WHERE id = ?", id);
        references.syncArticle(id, (String) row.get("cover_url"), (String) row.get("content"));
    }

    private long mediaServiceReferenceCount(long id) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM media_reference WHERE media_id = ?", Long.class, id);
    }

    private String adminToken() {
        return jwtTokenProvider.createAccessToken(userId, "ADMIN");
    }

    private long regularFileCount() throws Exception {
        if (!Files.exists(mediaRoot))
            return 0;
        try (var files = Files.walk(mediaRoot)) {
            return files.filter(Files::isRegularFile).count();
        }
    }
}
