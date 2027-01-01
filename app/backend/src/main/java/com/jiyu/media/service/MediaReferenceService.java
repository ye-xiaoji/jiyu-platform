package com.jiyu.media.service;

import com.jiyu.media.mapper.MediaReferenceMapper;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 写入侧与目标内容在同一事务内替换引用；不按内容可见性过滤。 */
@Service
@RequiredArgsConstructor
public class MediaReferenceService {
    private static final Pattern MEDIA = Pattern.compile("/api/media/([0-9]+)(?![0-9])");
    private final MediaReferenceMapper mapper;

    @Transactional
    public void syncPost(Long postId, List<String> images, String videoUrl) {
        Set<Long> ids = new LinkedHashSet<>();
        if (images != null) images.forEach(image -> extract(image, false, ids));
        extract(videoUrl, true, ids);
        replace("POST", postId, ids);
    }

    @Transactional
    public void syncArticle(Long articleId, String coverUrl, String content) {
        Set<Long> ids = new LinkedHashSet<>();
        extract(coverUrl, true, ids);
        extract(content, false, ids);
        replace("ARTICLE", articleId, ids);
    }

    @Transactional
    public void syncUserAvatar(Long userId, String avatarUrl) {
        Set<Long> ids = new LinkedHashSet<>();
        extract(avatarUrl, true, ids);
        replace("USER", userId, ids);
    }

    @Transactional
    public void syncProduct(Long productId, String coverUrl, List<String> images, String videoUrl) {
        Set<Long> ids = new LinkedHashSet<>();
        extract(coverUrl, true, ids);
        if (images != null) images.forEach(image -> extract(image, true, ids));
        extract(videoUrl, true, ids);
        replace("PRODUCT", productId, ids);
    }

    @Transactional
    public void clear(String targetType, Long targetId) {
        mapper.deleteByTarget(targetType, targetId);
    }

    private void replace(String type, Long targetId, Set<Long> ids) {
        mapper.deleteByTarget(type, targetId);
        for (Long id : ids) mapper.insertIgnore(id, type, targetId);
    }

    private void extract(String text, boolean exact, Set<Long> ids) {
        if (text == null) return;
        var matcher = MEDIA.matcher(text);
        while (matcher.find()) {
            if (exact && (matcher.start() != 0 || matcher.end() != text.length())) continue;
            try {
                long id = Long.parseLong(matcher.group(1));
                // 保留原编号拼接语义，前导零及超出 BIGINT 的数字不能误指向其他媒体。
                if (Long.toString(id).equals(matcher.group(1))) ids.add(id);
            } catch (NumberFormatException ignored) {
                // 任意内容中的超长数字不应阻止内容保存。
            }
        }
    }
}
