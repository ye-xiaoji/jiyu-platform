package com.jiyu.interaction.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.interaction.domain.FavoriteTargetType;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品、动态和文章收藏关系持久化对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("favorite")
public class FavoriteDO extends BaseDO {
    private Long userId;
    private FavoriteTargetType targetType;
    private Long targetId;
}
