package com.jiyu.media.infrastructure.persistence;

import lombok.Data;

/**
 * 批量媒体上传者查询结果。
 */
@Data
public class MediaOwnerRow {
    private Long id;
    private String username;
}
