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
import org.springframework.web.bind.annotation.RequestParam;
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

    /**
     * 上传媒体文件。
     * <p>
     * 只接受 jpg/jpeg/png/gif/webp 与 mp4/webm；按类型限制大小（图片 5MB、视频 50MB），并读取文件头
     * 魔数确认内容与扩展名一致，图片额外校验尺寸与像素上限。元数据落库失败时会补偿删除已写入存储
     * 的对象，避免留下无记录的孤儿文件。
     *
     * @param authentication 当前登录身份，作为媒体 ownerId。
     * @param file           multipart 字段，字段名必须为 file。
     * @param scene          可选业务场景（avatar/post/article/product/common），决定对象存储前缀。
     * @return 媒体视图，url 为 /api/media/{id}。
     */
    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<MediaDtos.View> upload(Authentication authentication, @RequestPart("file") MultipartFile file,
            @RequestParam(value = "scene", required = false) String scene) {
        return ApiResponse.success(mediaService.upload(Long.valueOf(authentication.getName()), file, scene));
    }

    /**
     * 公开读取媒体内容。
     * <p>
     * 匿名可读，统一返回 nosniff 与 1 小时公共缓存。只有视频支持 Range：合法区间返回 206 与
     * Content-Range，非法或多段区间返回 416 并在 Content-Range 中标出总长度；图片带 Range 也
     * 返回全量 200。元数据存在但存储对象缺失时按 MEDIA_NOT_FOUND 处理，不会返回半截内容。
     *
     * @param id    媒体 ID。
     * @param range 可选 Range 请求头，仅对视频生效。
     * @return 二进制流与缓存、区间相关响应头。
     */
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

    /**
     * 删除媒体。
     * <p>
     * 本人可删自己的媒体，管理员可删任意媒体；仍被动态、文章或用户头像引用时返回 MEDIA_IN_USE。
     * 先删除存储对象再软删元数据，存储删除失败返回 MEDIA_STORAGE_FAILED 且不修改元数据。
     *
     * @param authentication 当前登录身份，ROLE_ADMIN 额外放行他人媒体。
     * @param id             媒体 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        boolean admin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        mediaService.delete(Long.valueOf(authentication.getName()), admin, id);
        return ApiResponse.success(null);
    }

}
