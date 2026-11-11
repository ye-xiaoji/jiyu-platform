package com.jiyu.community.service;

import com.jiyu.media.service.MediaReferenceService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.error.RequestValidationException;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.common.web.PageResults;
import com.jiyu.community.enums.CommentTargetType;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.community.enums.HelpStatus;
import com.jiyu.community.enums.PostType;
import com.jiyu.community.mapper.CommentMapper;
import com.jiyu.community.entity.PostDO;
import com.jiyu.community.mapper.PostMapper;
import com.jiyu.community.dto.CommunityDtos;
import com.jiyu.interaction.service.InteractionService;
import com.jiyu.interaction.enums.FavoriteTargetType;
import com.jiyu.interaction.enums.LikeTargetType;
import java.util.List;
import java.util.Set;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 动态读写与级联删除；保留可见性、互动计数及原事务边界。 */
@Service
@RequiredArgsConstructor
public class PostService {
    private final PostMapper postMapper;
    private final CommentMapper commentMapper;
    private final ObjectMapper objectMapper;
    private final InteractionService interactionService;
    private final ContentAuthorResolver authorResolver;
    private final MediaReferenceService mediaReferenceService;

    /**
     * 分页读取动态并按白名单排序；匿名访问时 isOwner 恒为 false。
     */
    @Transactional(readOnly = true)
    public PageResult<CommunityDtos.PostView> listPosts(PageQuery query, Long currentUserId, Long authorId,
            String sort) {
        IPage<PostDO> page = postMapper.selectPageBySort(new Page<>(query.page(), query.size()), authorId, sort);
        Set<Long> postIds = page.getRecords().stream().map(PostDO::getId).collect(java.util.stream.Collectors.toSet());
        Set<Long> likedIds = interactionService.likedIds(currentUserId, LikeTargetType.POST, postIds);
        Set<Long> favoritedIds = interactionService.favoritedIds(currentUserId, FavoriteTargetType.POST, postIds);
        Map<Long, CommunityDtos.AuthorView> authors = authorResolver.authors(page.getRecords().stream().map(PostDO::getUserId).toList());
        return PageResults.of(page, post -> toPostView(post, currentUserId, likedIds.contains(post.getId()),
                                favoritedIds.contains(post.getId()), authors.get(post.getUserId())));
    }

    /**
     * 读取动态详情；不存在时统一按内容不存在处理。
     */
    @Transactional(readOnly = true)
    public CommunityDtos.PostDetailView postDetail(Long id, Long currentUserId) {
        PostDO post = requirePost(id);
        Set<Long> ids = Set.of(id);
        return toPostDetail(post, currentUserId,
                interactionService.likedIds(currentUserId, LikeTargetType.POST, ids).contains(id),
                interactionService.favoritedIds(currentUserId, FavoriteTargetType.POST, ids).contains(id));
    }

    /**
     * 发布动态并校验图片和视频的互斥规则。
     */
    @Transactional
    public CommunityDtos.PostDetailView createPost(Long userId, CommunityDtos.CreatePostRequest request) {
        List<String> images = request.images() == null ? List.of() : request.images();
        String videoUrl = blankToNull(request.videoUrl());
        validatePostMedia(images, videoUrl);
        PostDO post = new PostDO();
        post.setUserId(userId);
        post.setType(request.type());
        post.setHelpStatus(request.type() == PostType.HELP ? HelpStatus.OPEN : null);
        post.setText(request.text());
        post.setImages(writeImages(images));
        post.setVideoUrl(videoUrl);
        postMapper.insertCommunityPost(post);
        mediaReferenceService.syncPost(post.getId(), images, videoUrl);
        return toPostDetail(post, userId, false, false);
    }

    /**
     * 编辑动态只更新用户可编辑字段，并通过 user_id 条件保证本人隔离。
     */
    @Transactional
    public CommunityDtos.PostDetailView updatePost(Long userId, Long id, CommunityDtos.CreatePostRequest request) {
        PostDO existing = postMapper.selectOne(new LambdaQueryWrapper<PostDO>().eq(PostDO::getId, id)
                .eq(PostDO::getUserId, userId).eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
        if (existing == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        List<String> images = request.images() == null ? List.of() : request.images();
        String videoUrl = blankToNull(request.videoUrl());
        validatePostMedia(images, videoUrl);
        int affected = postMapper.updateCommunityPost(id, userId, request.type(), request.text(), writeImages(images),
                videoUrl,
                request.type() == PostType.HELP
                        ? (existing.getHelpStatus() == null ? HelpStatus.OPEN : existing.getHelpStatus())
                        : null);
        if (affected == 0)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        mediaReferenceService.syncPost(id, images, videoUrl);
        return postDetail(id, userId);
    }

    /**
     * 仅作者可幂等切换技术求助状态；非 HELP 动态不接受状态写入。
     */
    @Transactional
    public CommunityDtos.PostDetailView updateHelpStatus(Long userId, Long id, HelpStatus helpStatus) {
        PostDO post = postMapper.selectOne(new LambdaQueryWrapper<PostDO>().eq(PostDO::getId, id)
                .eq(PostDO::getUserId, userId).eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
        if (post == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        if (post.getType() != PostType.HELP) {
            throw new RequestValidationException("只有技术求助动态可以设置求助状态");
        }
        postMapper.updateHelpStatus(id, userId, helpStatus);
        return postDetail(id, userId);
    }

    /**
     * 仅允许本人删除动态，并在同一事务中删除其全部评论。
     */
    @Transactional
    public void deletePost(Long userId, Long id) {
        PostDO post = postMapper.selectOne(new LambdaQueryWrapper<PostDO>().eq(PostDO::getId, id)
                .eq(PostDO::getUserId, userId).eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
        if (post == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        deletePostCascade(id);
    }

    /**
     * 物理删除动态及其评论、互动关系；用户删除和管理员删除共用该事务级联助手。
     */
    @Transactional
    public void deletePostCascade(Long id) {
        if (postMapper.selectById(id) == null)
            return;
        commentMapper.deleteByTarget(CommentTargetType.POST, id);
        interactionService.clearPost(id);
        mediaReferenceService.clear("POST", id);
        postMapper.deleteById(id);
    }

    private PostDO requirePost(Long id) {
        PostDO post = postMapper.selectOne(new LambdaQueryWrapper<PostDO>().eq(PostDO::getId, id)
                .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
        if (post == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        return post;
    }

    private void validatePostMedia(List<String> images, String videoUrl) {
        if (!images.isEmpty() && videoUrl != null) {
            throw new RequestValidationException("图片和视频不能同时使用");
        }
    }

    private CommunityDtos.PostView toPostView(PostDO post, Long currentUserId, boolean isLiked, boolean isFavorited, CommunityDtos.AuthorView author) {
        return new CommunityDtos.PostView(post.getId(), post.getType(), post.getHelpStatus(), post.getText(),
                readImages(post.getImages()), post.getVideoUrl(), author, post.getCreatedAt(),
                isOwner(post.getUserId(), currentUserId), count(post.getLikeCount()), count(post.getFavoriteCount()),
                isLiked, isFavorited);
    }

    private CommunityDtos.PostDetailView toPostDetail(PostDO post, Long currentUserId, boolean isLiked,
            boolean isFavorited) {
        return new CommunityDtos.PostDetailView(post.getId(), post.getType(), post.getHelpStatus(), post.getText(),
                readImages(post.getImages()), post.getVideoUrl(), authorResolver.author(post.getUserId()), post.getCreatedAt(),
                isOwner(post.getUserId(), currentUserId), count(post.getLikeCount()), count(post.getFavoriteCount()),
                isLiked, isFavorited);
    }

    private boolean isOwner(Long authorId, Long currentUserId) {
        return currentUserId != null && authorId.equals(currentUserId);
    }

    private int count(Integer value) {
        return value == null ? 0 : value;
    }

    private JsonNode writeImages(List<String> images) {
        return objectMapper.valueToTree(images);
    }

    private List<String> readImages(JsonNode node) {
        try {
            if (!(node instanceof ArrayNode))
                return List.of();
            return objectMapper.convertValue(node,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception exception) {
            return List.of();
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
