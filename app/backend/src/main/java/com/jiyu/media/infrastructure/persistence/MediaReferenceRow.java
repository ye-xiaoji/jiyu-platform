package com.jiyu.media.infrastructure.persistence;

import lombok.Data;

/**
 * 媒体引用扫描结果。
 */
@Data
public class MediaReferenceRow {
    private Long mediaId;
    private String targetType;
    private Long targetId;
    private String title;
    private String url;
}
