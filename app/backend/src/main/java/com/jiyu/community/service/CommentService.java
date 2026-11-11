package com.jiyu.community.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.error.RequestValidationException;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.enums.CommentTargetType;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.community.entity.ArticleDO;
import com.jiyu.community.mapper.ArticleMapper;
import com.jiyu.community.entity.CommentDO;
import com.jiyu.community.mapper.CommentMapper;
import com.jiyu.community.entity.PostDO;
import com.jiyu.community.mapper.PostMapper;
import com.jiyu.community.dto.CommunityDtos;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 评论及一级回复读写；保留目标可见性与级联删除顺序。 */
@Service
@RequiredArgsConstructor
public class CommentService {
    private final PostMapper postMapper;
    private final ArticleMapper articleMapper;
    private final CommentMapper commentMapper;
    private final ContentAuthorResolver authorResolver;

    /**
     * 分页平铺读取一级评论和回复，按创建时间正序。
     */
    @Transactional(readOnly = true)
    public PageResult<CommunityDtos.CommentView> listComments(PageQuery query, CommentTargetType targetType,
            Long targetId, Long currentUserId) {
        ensureTarget(targetType, targetId);
        IPage<CommentDO> page = commentMapper.selectPage(new Page<>(query.page(), query.size()),
                new LambdaQueryWrapper<CommentDO>().eq(CommentDO::getTargetType, targetType)
                        .eq(CommentDO::getTargetId, targetId)
                        .eq(CommentDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE)
                        .and(wrapper -> wrapper.isNull(CommentDO::getParentId).or().notInSql(CommentDO::getParentId,
                                "SELECT id FROM comment WHERE visibility_status = 'HIDDEN'"))
                        .orderByAsc(CommentDO::getCreatedAt).orderByAsc(CommentDO::getId));
        Map<Long, CommunityDtos.AuthorView> authors = authorResolver.authors(page.getRecords().stream().map(CommentDO::getUserId).toList());
        return new PageResult<>(
                page.getRecords().stream().map(comment -> toCommentView(comment, currentUserId, authors.get(comment.getUserId()))).toList(),
                page.getCurrent(), page.getSize(), page.getTotal());
    }

    /**
     * 发布评论或一级回复；回复父评论必须属于同一目标且本身不是回复。
     */
    @Transactional
    public CommunityDtos.CommentView createComment(Long userId, CommunityDtos.CreateCommentRequest request) {
        ensureTarget(request.targetType(), request.targetId());
        if (request.parentId() != null) {
            CommentDO parent = commentMapper.selectById(request.parentId());
            if (parent == null) {
                throw new RequestValidationException("回复必须指向同一目标的一级评论");
            }
            if (parent.getVisibilityStatus() != ContentVisibilityStatus.VISIBLE) {
                throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
            }
            if (parent.getTargetType() != request.targetType() || !parent.getTargetId().equals(request.targetId())
                    || parent.getParentId() != null) {
                throw new RequestValidationException("回复必须指向同一目标的一级评论");
            }
        }
        CommentDO comment = new CommentDO();
        comment.setTargetType(request.targetType());
        comment.setTargetId(request.targetId());
        comment.setParentId(request.parentId());
        comment.setUserId(userId);
        comment.setContent(request.content());
        commentMapper.insert(comment);
        return toCommentView(comment, userId);
    }

    /**
     * 仅允许本人删除评论，并连带删除其直接子回复。
     */
    @Transactional
    public void deleteComment(Long userId, Long id) {
        CommentDO comment = commentMapper.selectOne(
                new LambdaQueryWrapper<CommentDO>().eq(CommentDO::getId, id).eq(CommentDO::getUserId, userId));
        if (comment == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        deleteCommentCascade(id);
    }

    /**
     * 物理删除评论及其直接子回复；重复删除视为成功，保证管理员动作幂等。
     */
    @Transactional
    public void deleteCommentCascade(Long id) {
        if (commentMapper.selectById(id) == null)
            return;
        commentMapper.delete(new LambdaQueryWrapper<CommentDO>().eq(CommentDO::getParentId, id));
        commentMapper.deleteById(id);
    }

    private void ensureTarget(CommentTargetType targetType, Long targetId) {
        boolean exists = targetType == CommentTargetType.POST
                ? postMapper.selectOne(new LambdaQueryWrapper<PostDO>().eq(PostDO::getId, targetId)
                        .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE)) != null
                : articleMapper.selectOne(new LambdaQueryWrapper<ArticleDO>().eq(ArticleDO::getId, targetId)
                        .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE)) != null;
        if (!exists)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    }

    private CommunityDtos.CommentView toCommentView(CommentDO comment, Long currentUserId) {
        return toCommentView(comment, currentUserId, authorResolver.author(comment.getUserId()));
    }

    private CommunityDtos.CommentView toCommentView(CommentDO comment, Long currentUserId, CommunityDtos.AuthorView author) {
        return new CommunityDtos.CommentView(comment.getId(), comment.getTargetType(), comment.getTargetId(),
                comment.getParentId(), comment.getContent(), author, comment.getCreatedAt(),
                isOwner(comment.getUserId(), currentUserId));
    }

    private boolean isOwner(Long authorId, Long currentUserId) {
        return currentUserId != null && authorId.equals(currentUserId);
    }
}
