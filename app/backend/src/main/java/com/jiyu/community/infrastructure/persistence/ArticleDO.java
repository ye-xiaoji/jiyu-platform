package com.jiyu.community.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.community.domain.ArticleCategory;
import com.jiyu.community.domain.ContentVisibilityStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 技术文章持久化对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("article")
public class ArticleDO extends BaseDO {
    private Long userId;
    private ArticleCategory category;
    private String title;
    private String coverUrl;
    private String summary;
    private String content;
    private ContentVisibilityStatus visibilityStatus;
    private Integer likeCount;
    private Integer favoriteCount;
}
