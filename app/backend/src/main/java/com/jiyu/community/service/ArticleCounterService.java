package com.jiyu.community.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jiyu.community.entity.ArticleDO;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.community.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 文章可见性与原子互动计数边界；沿用调用方事务，不依赖内容用例或互动服务。 */
@Service
@RequiredArgsConstructor
public class ArticleCounterService {
    private final ArticleMapper articleMapper;

    public boolean existsVisible(Long id) {
        return articleMapper.selectOne(new LambdaQueryWrapper<ArticleDO>().eq(ArticleDO::getId, id)
                .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE)) != null;
    }

    public int incrementLikeCount(Long id) {
        return articleMapper.incrementLikeCount(id);
    }

    public int decrementLikeCount(Long id) {
        return articleMapper.decrementLikeCount(id);
    }

    public Integer likeCount(Long id) {
        var article = articleMapper.selectById(id);
        return article == null ? 0 : article.getLikeCount();
    }

    public int incrementFavoriteCount(Long id) {
        return articleMapper.incrementFavoriteCount(id);
    }

    public int decrementFavoriteCount(Long id) {
        return articleMapper.decrementFavoriteCount(id);
    }

    public Integer favoriteCount(Long id) {
        var article = articleMapper.selectById(id);
        return article == null ? 0 : article.getFavoriteCount();
    }
}
