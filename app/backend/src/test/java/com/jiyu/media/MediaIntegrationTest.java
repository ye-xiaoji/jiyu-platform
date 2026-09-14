package com.jiyu.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.json.JsonMapper;
import com.jiyu.AbstractIntegrationTest;
import com.jiyu.common.security.JwtTokenProvider;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 本地媒体上传与公开读取回归；物理文件只写入 JUnit 临时目录。 */
@AutoConfigureMockMvc
class MediaIntegrationTest extends AbstractIntegrationTest {
  private static final byte[] ONE_PIXEL_PNG =
      Base64.getDecoder()
          .decode(
              "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
  private static final byte[] MINIMAL_MP4 =
      new byte[] {
        0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm', 0, 0, 0, 0, 'i', 's', 'o', 'm', 0, 0,
        0, 1
      };

  @TempDir static Path mediaRoot;

  @DynamicPropertySource
  static void mediaProperties(DynamicPropertyRegistry registry) {
    registry.add("jiyu.media.root", () -> mediaRoot.toString());
  }

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtTokenProvider jwtTokenProvider;
  @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;
  private String token;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    long userId =
        jdbc.queryForObject(
            "INSERT INTO sys_user (username,email,password_hash,nickname,role,status,email_verified,must_change_password,version,created_at,updated_at) "
                + "VALUES (?,?,?,?, 'USER','NORMAL',true,false,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP) RETURNING id",
            Long.class,
            "media-" + suffix,
            "media-" + suffix + "@example.com",
            "hash",
            "媒体用户");
    token = jwtTokenProvider.createAccessToken(userId, "USER");
  }

  @Test
  void uploadImageStoresMetadataAndPublicReadReturnsSameBytes() throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                multipart("/api/media")
                    .file(
                        new MockMultipartFile("file", "anything.png", "text/plain", ONE_PIXEL_PNG))
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("OK"))
            .andExpect(jsonPath("$.data.mediaType").value("IMAGE"))
            .andExpect(jsonPath("$.data.mimeType").value("image/png"))
            .andReturn();
    long id =
        JsonMapper.builder()
            .build()
            .readTree(result.getResponse().getContentAsString())
            .path("data")
            .path("id")
            .asLong();
    try (var paths = Files.list(mediaRoot)) {
      assertThat(paths.findAny()).isPresent();
    }
    assertThat(
            mockMvc
                .perform(get("/api/media/" + id))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray())
        .containsExactly(ONE_PIXEL_PNG);
  }

  @Test
  void fakeImageExtensionIsRejectedAndNoFileRemains() throws Exception {
    mockMvc
        .perform(
            multipart("/api/media")
                .file(
                    new MockMultipartFile(
                        "file", "fake.jpg", "image/jpeg", "not an image".getBytes()))
                .header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("MEDIA_INVALID_IMAGE"));
    try (var files = Files.list(mediaRoot)) {
      assertThat(files).noneMatch(path -> path.getFileName().toString().startsWith(".upload-"));
    }
  }

  @Test
  void commonImageFormatsAreAcceptedByContentSniffing() throws Exception {
    for (String format : new String[] {"jpg", "png", "gif"}) {
      ByteArrayOutputStream output = new ByteArrayOutputStream();
      assertThat(
              javax.imageio.ImageIO.write(
                  new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), format, output))
          .isTrue();
      mockMvc
          .perform(
              multipart("/api/media")
                  .file(
                      new MockMultipartFile(
                          "file",
                          "image." + format,
                          "application/octet-stream",
                          output.toByteArray()))
                  .header("Authorization", "Bearer " + token))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.code").value("OK"))
          .andExpect(
              jsonPath("$.data.mimeType")
                  .value(format.equals("jpg") ? "image/jpeg" : "image/" + format));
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
    mockMvc
        .perform(
            multipart("/api/media")
                .file(new MockMultipartFile("file", "image.webp", "application/octet-stream", webp))
                .header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("OK"))
        .andExpect(jsonPath("$.data.mimeType").value("image/webp"));
  }

  @Test
  void publicReadIsOpenButUploadRequiresAuthentication() throws Exception {
    mockMvc.perform(get("/api/media/999999")).andExpect(status().isOk());
    mockMvc
        .perform(
            multipart("/api/media")
                .file(new MockMultipartFile("file", "a.png", "image/png", ONE_PIXEL_PNG)))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void videoSupportsRangeRead() throws Exception {
    String response =
        mockMvc
            .perform(
                multipart("/api/media")
                    .file(
                        new MockMultipartFile(
                            "file", "clip.mp4", "application/octet-stream", MINIMAL_MP4))
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("OK"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    long id = JsonMapper.builder().build().readTree(response).path("data").path("id").asLong();
    mockMvc
        .perform(get("/api/media/" + id).header("Range", "bytes=0-2"))
        .andExpect(status().isPartialContent())
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                .string("Content-Range", "bytes 0-2/24"))
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                .string("Content-Length", "3"));
  }
}
