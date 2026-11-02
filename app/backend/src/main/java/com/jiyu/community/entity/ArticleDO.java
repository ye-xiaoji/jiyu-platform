package com.jiyu.community.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.community.enums.ArticleCategory;
import com.jiyu.community.enums.ContentVisibilityStatus;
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
