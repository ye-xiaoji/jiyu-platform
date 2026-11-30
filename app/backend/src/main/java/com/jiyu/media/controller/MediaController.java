package com.jiyu.media.controller;
import com.jiyu.media.dto.MediaDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.media.service.MediaService;
import com.jiyu.media.entity.MediaFileDO;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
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

/**
 * 媒体公开读取及登录上传接口。
 */
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaController {
    private final MediaService mediaService;

    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<MediaDtos.View> upload(Authentication authentication, @RequestPart("file") MultipartFile file) {
        return ApiResponse.success(mediaService.upload(Long.valueOf(authentication.getName()), file));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> read(@PathVariable Long id,
            @RequestHeader(value = "Range", required = false) String range) throws IOException {
        MediaFileDO media = mediaService.getActive(id);
        long length = mediaService.size(id);
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, media.getMimeType());
        headers.set(HttpHeaders.CONTENT_LENGTH, String.valueOf(length));
        headers.set(HttpHeaders.CACHE_CONTROL, "public, max-age=3600");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
        if (media.getMediaType() == com.jiyu.media.enums.MediaType.VIDEO && range != null
                && range.startsWith("bytes=")) {
            ByteRange requested = parseRange(range, length);
            if (requested == null) {
                headers.set(HttpHeaders.CONTENT_RANGE, "bytes */" + length);
                return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE).headers(headers).build();
            }
            long start = requested.start();
            long end = requested.end();
            headers.set(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + length);
            headers.set(HttpHeaders.CONTENT_LENGTH, String.valueOf(end - start + 1));
            return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT).headers(headers)
                    .body(new InputStreamResource(mediaService.open(id, start, end - start + 1)));
        }
        return ResponseEntity.ok().headers(headers).body(new InputStreamResource(mediaService.open(id, 0, length)));
    }

    private ByteRange parseRange(String header, long length) {
        try {
            String value = header.substring("bytes=".length());
            if (value.isBlank() || value.indexOf(',') >= 0)
                return null;
            String[] parts = value.split("-", -1);
            if (parts.length != 2)
                return null;
            if (parts[0].isBlank()) {
                long suffixLength = Long.parseLong(parts[1]);
                if (suffixLength <= 0)
                    return null;
                long start = Math.max(0, length - suffixLength);
                return new ByteRange(start, length - 1);
            }
            long start = Long.parseLong(parts[0]);
            long end = parts[1].isBlank() ? length - 1 : Long.parseLong(parts[1]);
            if (start < 0 || start >= length || end < start)
                return null;
            return new ByteRange(start, Math.min(end, length - 1));
        } catch (NumberFormatException | ArithmeticException ex) {
            return null;
        }
    }

    private record ByteRange(long start, long end) {
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        boolean admin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        mediaService.delete(Long.valueOf(authentication.getName()), admin, id);
        return ApiResponse.success(null);
    }

}
