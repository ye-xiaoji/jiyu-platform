package com.jiyu.community.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jiyu.community.entity.PostDO;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.community.mapper.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 动态可见性与原子互动计数边界；沿用调用方事务，不依赖内容用例或互动服务。 */
@Service
@RequiredArgsConstructor
public class PostCounterService {
    private final PostMapper postMapper;

    public boolean existsVisible(Long id) {
        return postMapper.selectOne(new LambdaQueryWrapper<PostDO>().eq(PostDO::getId, id)
                .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE)) != null;
    }

    public int incrementLikeCount(Long id) {
        return postMapper.incrementLikeCount(id);
    }

    public int decrementLikeCount(Long id) {
        return postMapper.decrementLikeCount(id);
    }

    public Integer likeCount(Long id) {
        var post = postMapper.selectById(id);
        return post == null ? 0 : post.getLikeCount();
    }

    public int incrementFavoriteCount(Long id) {
        return postMapper.incrementFavoriteCount(id);
    }

    public int decrementFavoriteCount(Long id) {
        return postMapper.decrementFavoriteCount(id);
    }

    public Integer favoriteCount(Long id) {
        var post = postMapper.selectById(id);
        return post == null ? 0 : post.getFavoriteCount();
    }
}
