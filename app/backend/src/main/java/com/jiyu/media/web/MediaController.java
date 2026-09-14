package com.jiyu.media.web;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.media.application.MediaService;
import com.jiyu.media.infrastructure.persistence.MediaFileDO;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 媒体公开读取及登录上传接口。 */
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaController {
  private final MediaService mediaService;

  @PostMapping(consumes = "multipart/form-data")
  public ApiResponse<MediaDtos.View> upload(
      Authentication authentication, @RequestPart("file") MultipartFile file) {
    return ApiResponse.success(mediaService.upload(Long.valueOf(authentication.getName()), file));
  }

  @GetMapping("/{id}")
  public ResponseEntity<Resource> read(
      @PathVariable Long id, @RequestHeader(value = "Range", required = false) String range)
      throws IOException {
    MediaFileDO media = mediaService.getActive(id);
    Path path = mediaService.readPath(id);
    long length = Files.size(path);
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.CONTENT_TYPE, media.getMimeType());
    headers.set(HttpHeaders.CONTENT_LENGTH, String.valueOf(length));
    headers.set(HttpHeaders.CACHE_CONTROL, "public, max-age=3600");
    headers.set("X-Content-Type-Options", "nosniff");
    if (media.getMediaType() == com.jiyu.media.domain.MediaType.VIDEO
        && range != null
        && range.startsWith("bytes=")) {
      long start = Long.parseLong(range.substring(6).split("-", 2)[0]);
      long end =
          Math.min(
              length - 1,
              range.substring(6).split("-", 2).length > 1 && !range.endsWith("-")
                  ? Long.parseLong(range.substring(6).split("-", 2)[1])
                  : length - 1);
      if (start < 0 || start > end || start >= length)
        return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
            .headers(headers)
            .build();
      headers.set(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + length);
      headers.set(HttpHeaders.CONTENT_LENGTH, String.valueOf(end - start + 1));
      InputStream stream = Files.newInputStream(path);
      stream.skip(start);
      return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
          .headers(headers)
          .body(
              new org.springframework.core.io.InputStreamResource(
                  new BoundedInputStream(stream, end - start + 1)));
    }
    return ResponseEntity.ok().headers(headers).body(new FileSystemResource(path));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
    boolean admin =
        authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    mediaService.delete(Long.valueOf(authentication.getName()), admin, id);
    return ApiResponse.success(null);
  }

  private static final class BoundedInputStream extends InputStream {
    private final InputStream delegate;
    private long remaining;

    private BoundedInputStream(InputStream delegate, long remaining) {
      this.delegate = delegate;
      this.remaining = remaining;
    }

    public int read() throws IOException {
      if (remaining <= 0) return -1;
      int value = delegate.read();
      if (value >= 0) remaining--;
      return value;
    }

    public int read(byte[] bytes, int offset, int length) throws IOException {
      if (remaining <= 0) return -1;
      int count = delegate.read(bytes, offset, (int) Math.min(length, remaining));
      if (count > 0) remaining -= count;
      return count;
    }

    public void close() throws IOException {
      delegate.close();
    }
  }
}
