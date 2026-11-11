package com.jiyu.community.mapper;
import com.jiyu.community.entity.ArticleDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyu.community.enums.ContentVisibilityStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 技术文章数据访问接口。
 */
@Mapper
public interface ArticleMapper extends BaseMapper<ArticleDO> {
    @Update("UPDATE article SET category = #{category}, title = #{title}, summary = #{summary}, "
            + "cover_url = #{coverUrl}, content = #{content}, updated_at = CURRENT_TIMESTAMP, "
            + "version = version + 1 WHERE id = #{id} AND user_id = #{userId} " + "AND visibility_status = 'VISIBLE'")
    int updateCommunityArticle(@Param("id") Long id, @Param("userId") Long userId,
            @Param("category") com.jiyu.community.enums.ArticleCategory category, @Param("title") String title,
            @Param("summary") String summary, @Param("coverUrl") String coverUrl, @Param("content") String content);

    /**
     * 重复隐藏或恢复不更新版本和审计时间，保证状态操作本身幂等。
     */
    @Update("UPDATE article SET visibility_status = #{status}, updated_at = CURRENT_TIMESTAMP, "
            + "version = version + 1 WHERE id = #{id} AND visibility_status <> #{status}")
    int updateVisibility(@Param("id") Long id, @Param("status") ContentVisibilityStatus status);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE article SET like_count = like_count + 1 WHERE id = #{id}")
    int incrementLikeCount(@Param("id") Long id);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE article SET like_count = GREATEST(like_count - 1, 0) WHERE id = #{id}")
    int decrementLikeCount(@Param("id") Long id);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE article SET favorite_count = favorite_count + 1 WHERE id = #{id}")
    int incrementFavoriteCount(@Param("id") Long id);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE article SET favorite_count = GREATEST(favorite_count - 1, 0) WHERE id = #{id}")
    int decrementFavoriteCount(@Param("id") Long id);
}
