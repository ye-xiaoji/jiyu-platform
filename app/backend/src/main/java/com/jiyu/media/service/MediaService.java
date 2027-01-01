package com.jiyu.media.service;

import com.jiyu.media.mapper.MediaReferenceMapper;

import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.error.RequestValidationException;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.media.enums.MediaType;
import com.jiyu.media.config.MediaProperties;
import com.jiyu.media.entity.MediaFileDO;
import com.jiyu.media.mapper.MediaFileMapper;
import com.jiyu.media.projection.MediaOwnerRow;
import com.jiyu.media.projection.MediaReferenceRow;
import com.jiyu.media.storage.MediaStorage;
import com.jiyu.media.dto.MediaDtos;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/**
 * 媒体上传、读取、删除与孤立清理。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MediaService {
    private static final Set<String> ALLOWED_SCENES = Set.of("avatar", "post", "article", "product", "common");

    private final MediaFileMapper mediaFileMapper;
    private final MediaReferenceMapper mediaReferenceMapper;
    private final MediaStorage mediaStorage;
    private final MediaProperties properties;
    private final PlatformTransactionManager transactionManager;

    @Transactional
    public MediaDtos.View upload(Long ownerId, MultipartFile file, String scene) {
        String normalizedScene = normalizeScene(scene);
        if (file == null || file.isEmpty() || file.getOriginalFilename() == null) {
            throw new BizException(ErrorCode.MEDIA_EMPTY_FILE);
        }
        String extension = extension(file.getOriginalFilename());
        MediaType type = mediaType(extension);
        long maxSize = type == MediaType.IMAGE ? properties.getImageMaxSize().toBytes()
                : properties.getVideoMaxSize().toBytes();
        Path temp = null;
        String storageKey = null;
        try {
            temp = mediaStorage.createTemp();
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, temp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            long size = Files.size(temp);
            if (size <= 0)
                throw new BizException(ErrorCode.MEDIA_EMPTY_FILE);
            if (size > maxSize)
                throw new BizException(ErrorCode.MEDIA_TOO_LARGE);
            String mime = sniffMime(temp, type, extension);
            Integer width = null;
            Integer height = null;
            if (type == MediaType.IMAGE) {
                BufferedImage image = ImageIO.read(temp.toFile());
                if (image == null && extension.equals("webp")) {
                    int[] dimensions = webpDimensions(readHeader(temp, 32));
                    if (dimensions != null) {
                        width = dimensions[0];
                        height = dimensions[1];
                    }
                }
                if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                    if (width == null || height == null) {
                        throw new BizException(ErrorCode.MEDIA_INVALID_IMAGE, "图片内容无法解析");
                    }
                }
                int imageWidth = image == null ? width : image.getWidth();
                int imageHeight = image == null ? height : image.getHeight();
                if ((long) imageWidth * imageHeight > properties.getMaxPixels()) {
                    throw new BizException(ErrorCode.MEDIA_INVALID_IMAGE, "图片像素总数超过限制");
                }
                width = imageWidth;
                height = imageHeight;
            }
            YearMonth month = YearMonth.now();
            storageKey = String.format("%s/%04d/%02d/%s.%s", normalizedScene, month.getYear(),
                    month.getMonthValue(), UUID.randomUUID(), extension);
            mediaStorage.save(temp, storageKey, mime);
            temp = null;
            MediaFileDO media = new MediaFileDO();
            media.setOwnerId(ownerId);
            media.setMediaType(type);
            media.setStorageKey(storageKey);
            media.setOriginalName(file.getOriginalFilename());
            media.setMimeType(mime);
            media.setSizeBytes(size);
            media.setWidth(width);
            media.setHeight(height);
            mediaFileMapper.insert(media);
            return view(media);
        } catch (BizException ex) {
            deleteQuietly(temp, storageKey);
            throw ex;
        } catch (IOException | RuntimeException ex) {
            deleteQuietly(temp, storageKey);
            throw new BizException(ErrorCode.MEDIA_STORAGE_FAILED, "媒体文件处理失败");
        }
    }

    private static String normalizeScene(String scene) {
        if (scene == null || scene.isBlank()) return "common";
        String normalized = scene.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_SCENES.contains(normalized)) {
            throw new RequestValidationException("媒体上传场景无效");
        }
        return normalized;
    }

    public MediaFileDO getActive(Long id) {
        MediaFileDO media = mediaFileMapper.selectActiveById(id);
        if (media == null || !mediaStorage.exists(media.getStorageKey())) {
            throw new BizException(ErrorCode.MEDIA_NOT_FOUND);
        }
        return media;
    }

    public long size(Long id) throws IOException {
        MediaFileDO media = getActive(id);
        return mediaStorage.size(media.getStorageKey());
    }

    public InputStream open(Long id, long offset, long length) throws IOException {
        MediaFileDO media = getActive(id);
        return mediaStorage.open(media.getStorageKey(), offset, length);
    }

    @Transactional
    public void delete(Long userId, boolean admin, Long id) {
        MediaFileDO media = mediaFileMapper.selectActiveById(id);
        if (media == null || (!admin && !userId.equals(media.getOwnerId()))) {
            throw new BizException(ErrorCode.MEDIA_NOT_FOUND);
        }
        if (mediaReferenceMapper.countReferences(id) > 0) {
            throw new BizException(ErrorCode.MEDIA_IN_USE);
        }
        try {
            mediaStorage.delete(media.getStorageKey());
            mediaFileMapper.softDelete(id);
        } catch (IOException ex) {
            throw new BizException(ErrorCode.MEDIA_STORAGE_FAILED, "媒体文件删除失败，请稍后重试");
        }
    }

    public PageResult<MediaDtos.AdminView> listAdmin(PageQuery query, MediaType type, Boolean orphan, String sort) {
        long total = mediaFileMapper.countAdmin(type, orphan);
        List<MediaFileDO> page = mediaFileMapper.selectAdminPage((long) (query.page() - 1) * query.size(),
                query.size(), type, orphan, sort);
        Map<Long, List<MediaDtos.ReferenceView>> references = batchReferences(page);
        Map<Long, Long> referenceCounts = page.isEmpty() ? Map.of() : mediaReferenceMapper
                .selectCountsByMediaIds(page.stream().map(MediaFileDO::getId).toList()).stream()
                .collect(Collectors.toMap(com.jiyu.media.projection.MediaReferenceCountRow::mediaId,
                        com.jiyu.media.projection.MediaReferenceCountRow::referenceCount));
        Map<Long, String> ownerNames = batchOwnerNames(page);
        List<MediaDtos.AdminView> items = page.stream().map(media -> adminView(media, references, ownerNames, referenceCounts)).toList();
        return new PageResult<>(items, query.page(), query.size(), total);
    }

    public long orphanCount() {
        return mediaFileMapper.countAdmin(null, true);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public long cleanupOrphans() {
        TransactionTemplate deletion = new TransactionTemplate(transactionManager);
        deletion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        long count = 0;
        for (MediaFileDO media : orphanMedia()) {
            // 快照后可能新增引用；条件更新重新判断，并独立提交后才执行不可回滚的文件删除。
            Integer changed = deletion.execute(status -> mediaFileMapper.softDeleteIfOrphan(media.getId()));
            if (changed == null || changed != 1)
                continue;
            count++;
            try {
                mediaStorage.delete(media.getStorageKey());
            } catch (IOException ex) {
                // 软删已提交；保留磁盘残留的明确记录，不能伪称删除成功或回滚元数据。
                log.warn("媒体 GC 软删已提交但物理删除失败，磁盘文件残留：mediaId={}", media.getId(), ex);
            }
        }
        return count;
    }

    private List<MediaFileDO> orphanMedia() {
        Instant cutoff = Instant.now().minus(properties.getOrphanGracePeriod());
        return mediaFileMapper.selectOrphansBefore(cutoff);
    }

    private Map<Long, List<MediaDtos.ReferenceView>> batchReferences(List<MediaFileDO> media) {
        if (media.isEmpty())
            return Collections.emptyMap();
        return mediaReferenceMapper.selectReferencesByMediaIds(media.stream().map(MediaFileDO::getId).toList()).stream()
                .collect(
                        Collectors.groupingBy(MediaReferenceRow::getMediaId,
                                Collectors.mapping(row -> new MediaDtos.ReferenceView(row.getTargetType(),
                                        row.getTargetId(), row.getTitle(), absoluteWebUrl(row.getUrl())),
                                        Collectors.toList())));
    }

    private Map<Long, String> batchOwnerNames(List<MediaFileDO> media) {
        List<Long> ownerIds = media.stream().map(MediaFileDO::getOwnerId).filter(id -> id != null).distinct().toList();
        if (ownerIds.isEmpty())
            return Collections.emptyMap();
        return mediaFileMapper.selectOwnerUsernames(ownerIds).stream()
                .collect(Collectors.toMap(MediaOwnerRow::getId, MediaOwnerRow::getUsername));
    }

    private MediaDtos.AdminView adminView(MediaFileDO media, Map<Long, List<MediaDtos.ReferenceView>> referencesByMedia,
            Map<Long, String> ownerNames, Map<Long, Long> referenceCounts) {
        List<MediaDtos.ReferenceView> references = referencesByMedia.getOrDefault(media.getId(),
                Collections.emptyList());
        long referenceCount = referenceCounts.getOrDefault(media.getId(), 0L);
        return new MediaDtos.AdminView(view(media), media.getOwnerId(), ownerNames.get(media.getOwnerId()),
                referenceCount, referenceCount == 0, referenceCount == 0 ? "未关联" : "已关联", references);
    }

    private String absoluteWebUrl(String relativeUrl) {
        if (relativeUrl == null || relativeUrl.isBlank())
            return relativeUrl;
        String base = properties.getWebBaseUrl();
        if (base == null || base.isBlank())
            return relativeUrl;
        return base.replaceAll("/+$", "") + (relativeUrl.startsWith("/") ? relativeUrl : "/" + relativeUrl);
    }

    private MediaDtos.View view(MediaFileDO media) {
        return new MediaDtos.View(media.getId(), "/api/media/" + media.getId(), media.getMediaType(),
                media.getMimeType(), media.getSizeBytes(), media.getWidth(), media.getHeight(), media.getOriginalName(),
                media.getCreatedAt());
    }

    private MediaType mediaType(String extension) {
        if (List.of("jpg", "jpeg", "png", "gif", "webp").contains(extension))
            return MediaType.IMAGE;
        if (List.of("mp4", "webm").contains(extension))
            return MediaType.VIDEO;
        throw new BizException(ErrorCode.MEDIA_TYPE_NOT_ALLOWED, "媒体扩展名不被允许");
    }

    private String sniffMime(Path file, MediaType type, String extension) throws IOException {
        byte[] bytes = readHeader(file, 32);
        boolean matches = switch (extension) {
        case "jpg", "jpeg" ->
            bytes.length >= 3 && (bytes[0] & 255) == 255 && (bytes[1] & 255) == 216 && (bytes[2] & 255) == 255;
        case "png" -> startsWith(bytes, new byte[] { (byte) 137, 80, 78, 71 });
        case "gif" -> startsWith(bytes, new byte[] { 'G', 'I', 'F' });
        case "webp" -> bytes.length >= 12 && startsWith(bytes, new byte[] { 'R', 'I', 'F', 'F' }) && bytes[8] == 'W'
                && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
        case "mp4" -> bytes.length >= 8 && bytes[4] == 'f' && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p';
        case "webm" -> startsWith(bytes, new byte[] { 0x1A, 0x45, (byte) 0xDF, (byte) 0xA3 });
        default -> false;
        };
        if (!matches)
            throw new BizException(
                    type == MediaType.IMAGE ? ErrorCode.MEDIA_INVALID_IMAGE : ErrorCode.MEDIA_TYPE_NOT_ALLOWED,
                    "媒体内容与扩展名不匹配");
        return switch (extension) {
        case "jpg", "jpeg" -> "image/jpeg";
        case "png" -> "image/png";
        case "gif" -> "image/gif";
        case "webp" -> "image/webp";
        case "mp4" -> "video/mp4";
        case "webm" -> "video/webm";
        default -> throw new BizException(ErrorCode.MEDIA_TYPE_NOT_ALLOWED);
        };
    }

    private boolean startsWith(byte[] value, byte[] prefix) {
        if (value.length < prefix.length)
            return false;
        for (int i = 0; i < prefix.length; i++)
            if (value[i] != prefix[i])
                return false;
        return true;
    }

    private String extension(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1)
            throw new BizException(ErrorCode.MEDIA_TYPE_NOT_ALLOWED, "媒体扩展名不被允许");
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private int[] webpDimensions(byte[] bytes) {
        if (bytes.length < 30)
            return null;
        String chunk = new String(bytes, 12, 4, java.nio.charset.StandardCharsets.US_ASCII);
        if ("VP8X".equals(chunk)) {
            int width = 1 + (bytes[24] & 255) | (bytes[25] & 255) << 8 | (bytes[26] & 255) << 16;
            int height = 1 + (bytes[27] & 255) | (bytes[28] & 255) << 8 | (bytes[29] & 255) << 16;
            return new int[] { width, height };
        }
        return null;
    }

    private byte[] readHeader(Path file, int maxBytes) throws IOException {
        byte[] header = new byte[maxBytes];
        int offset = 0;
        try (InputStream input = Files.newInputStream(file)) {
            while (offset < maxBytes) {
                int read = input.read(header, offset, maxBytes - offset);
                if (read < 0)
                    break;
                if (read == 0)
                    continue;
                offset += read;
            }
        }
        return offset == maxBytes ? header : java.util.Arrays.copyOf(header, offset);
    }

    private void deleteQuietly(Path temp, String key) {
        try {
            if (temp != null)
                Files.deleteIfExists(temp);
        } catch (IOException ignored) {
        }
        try {
            if (key != null)
                mediaStorage.delete(key);
        } catch (IOException ignored) {
        }
    }
}
