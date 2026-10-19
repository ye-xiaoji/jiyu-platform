package com.jiyu.community.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.community.domain.ContentVisibilityStatus;
import com.jiyu.community.domain.HelpStatus;
import com.jiyu.community.domain.PostType;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动态持久化对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("post")
public class PostDO extends BaseDO {
    private Long userId;
    private PostType type;
    private HelpStatus helpStatus;
    private String text;
    private String images;
    private String videoUrl;
    private ContentVisibilityStatus visibilityStatus;
    private Integer likeCount;
    private Integer favoriteCount;
}
