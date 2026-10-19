package com.jiyu.interaction.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.interaction.domain.LikeTargetType;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 内容点赞关系持久化对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("content_like")
public class ContentLikeDO extends BaseDO {
    private Long userId;
    private LikeTargetType targetType;
    private Long targetId;
}
