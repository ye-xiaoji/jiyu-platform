package com.jiyu.media.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.media.domain.MediaType;
import java.time.Instant;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 媒体文件元数据。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("media_file")
public class MediaFileDO extends BaseDO {
    private Long ownerId;
    private MediaType mediaType;
    private String storageKey;
    private String originalName;
    private String mimeType;
    private Long sizeBytes;
    private Integer width;
    private Integer height;
    private Instant deletedAt;
}
