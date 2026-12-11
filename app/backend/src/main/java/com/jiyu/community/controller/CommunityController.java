package com.jiyu.community.controller;
import com.jiyu.community.dto.CommunityDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.service.PostService;
import com.jiyu.community.service.ArticleService;
import com.jiyu.community.service.CommentService;
import com.jiyu.community.enums.ArticleCategory;
import com.jiyu.community.enums.CommentTargetType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import com.jiyu.common.security.CurrentUser;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 技术社区动态、文章和统一评论接口。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommunityController {
    private final PostService postService;
    private final ArticleService articleService;
    private final CommentService commentService;

    /**
     * 公开分页读取动态。
     * <p>
     * 排序只接受白名单 latest / hot / recommended，其他值参数校验失败；可按作者过滤。
     * 管理员隐藏的动态不出现在结果中。登录用户额外获得点赞、收藏与是否本人发布。
     *
     * @param query          分页参数。
     * @param authorId       可选作者筛选。
     * @param sort           排序：latest（最新）、hot（热门）、recommended（推荐）。
     * @param authentication 可选身份，用于回填互动状态与 isOwner。
     * @return 动态列表分页。
     */
    @GetMapping("/posts")
    public ApiResponse<PageResult<CommunityDtos.PostView>> listPosts(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) Long authorId,
            @RequestParam(defaultValue = "latest") @Pattern(regexp = "latest|hot|recommended", message = "排序参数不正确") String sort,
            Authentication authentication) {
        return ApiResponse.success(postService.listPosts(query, CurrentUser.optionalId(authentication), authorId, sort));
    }

    /**
     * 公开读取动态详情。
     * <p>
     * 不存在或已被管理员隐藏统一返回 CONTENT_NOT_FOUND，不区分两种情况。
     *
     * @param id             动态 ID。
     * @param authentication 可选身份，用于回填互动状态。
     * @return 动态详情，含作者、正文、媒体与互动计数。
     */
    @GetMapping("/posts/{id}")
    public ApiResponse<CommunityDtos.PostDetailView> postDetail(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(postService.postDetail(id, CurrentUser.optionalId(authentication)));
    }

    /**
     * 登录用户发布动态。
     * <p>
     * 图片最多 9 张且与视频互斥（同时提供会参数校验失败）；类型为 HELP 时初始求助状态为 OPEN。
     * 发布时同步写入媒体引用关系，供后续删除保护使用。
     *
     * @param authentication 当前登录身份。
     * @param request        动态类型、正文、图片列表或视频 URL。
     * @return 新动态详情。
     */
    @PostMapping("/posts")
    public ApiResponse<CommunityDtos.PostDetailView> createPost(Authentication authentication,
            @Valid @RequestBody CommunityDtos.CreatePostRequest request) {
        return ApiResponse.success(postService.createPost(CurrentUser.requireId(authentication), request));
    }

    /**
     * 编辑本人的动态。
     * <p>
     * 更新条件带 user_id，他人动态与已隐藏动态统一返回 CONTENT_NOT_FOUND；计数、作者和创建时间
     * 由更新 SQL 明确排除，不能被请求覆盖。
     *
     * @param authentication 当前登录身份。
     * @param id             动态 ID。
     * @param request        可编辑字段：类型、正文、图片或视频。
     * @return 更新后的动态详情。
     */
    @PutMapping("/posts/{id}")
    public ApiResponse<CommunityDtos.PostDetailView> updatePost(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody CommunityDtos.CreatePostRequest request) {
        return ApiResponse.success(postService.updatePost(CurrentUser.requireId(authentication), id, request));
    }

    /**
     * 删除本人的动态。
     * <p>
     * 同一事务内级联删除该动态的评论与互动关系；非本人或已隐藏返回 CONTENT_NOT_FOUND。
     *
     * @param authentication 当前登录身份。
     * @param id             动态 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/posts/{id}")
    public ApiResponse<Void> deletePost(Authentication authentication, @PathVariable Long id) {
        postService.deletePost(CurrentUser.requireId(authentication), id);
        return ApiResponse.success(null);
    }

    /**
     * 作者标记或撤销技术求助的已解决状态。
     * <p>
     * 只有作者本人、且动态类型为 HELP 时可用，其他类型返回参数校验错误；重复设置同一状态保持幂等；
     * 非本人或已隐藏返回 CONTENT_NOT_FOUND。
     *
     * @param authentication 当前登录身份。
     * @param id             动态 ID。
     * @param request        目标求助状态：OPEN 或 RESOLVED。
     * @return 更新后的动态详情。
     */
    @PatchMapping("/posts/{id}/help-status")
    public ApiResponse<CommunityDtos.PostDetailView> updateHelpStatus(Authentication authentication,
            @PathVariable Long id, @Valid @RequestBody CommunityDtos.UpdateHelpStatusRequest request) {
        return ApiResponse.success(postService.updateHelpStatus(CurrentUser.requireId(authentication), id, request.status()));
    }

    /**
     * 公开分页读取技术文章。
     * <p>
     * 可按分类与作者筛选，分类为空表示全部；管理员隐藏的文章不出现在结果中。
     * 登录用户额外获得点赞、收藏与是否本人发布。
     *
     * @param query          分页参数。
     * @param category       可选文章分类。
     * @param authorId       可选作者筛选。
     * @param authentication 可选身份，用于回填互动状态与 isOwner。
     * @return 文章列表分页。
     */
    @GetMapping("/articles")
    public ApiResponse<PageResult<CommunityDtos.ArticleView>> listArticles(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ArticleCategory category, @RequestParam(required = false) Long authorId,
            Authentication authentication) {
        return ApiResponse
                .success(articleService.listArticles(query, category, CurrentUser.optionalId(authentication), authorId));
    }

    /**
     * 公开读取文章详情。
     * <p>
     * 不存在或已被管理员隐藏统一返回 CONTENT_NOT_FOUND。
     *
     * @param id             文章 ID。
     * @param authentication 可选身份，用于回填互动状态。
     * @return 文章详情，含 Markdown 正文与互动计数。
     */
    @GetMapping("/articles/{id}")
    public ApiResponse<CommunityDtos.ArticleDetailView> articleDetail(@PathVariable Long id,
            Authentication authentication) {
        return ApiResponse.success(articleService.articleDetail(id, CurrentUser.optionalId(authentication)));
    }

    /**
     * 登录用户发布技术文章。
     * <p>
     * 正文按纯文本 Markdown 存储，长度受 20000 字符上限约束；发布时同步写入媒体引用关系，
     * 覆盖封面与正文中的站内媒体地址。
     *
     * @param authentication 当前登录身份。
     * @param request        分类、标题、摘要、封面与正文。
     * @return 新文章详情。
     */
    @PostMapping("/articles")
    public ApiResponse<CommunityDtos.ArticleDetailView> createArticle(Authentication authentication,
            @Valid @RequestBody CommunityDtos.CreateArticleRequest request) {
        return ApiResponse.success(articleService.createArticle(CurrentUser.requireId(authentication), request));
    }

    /**
     * 编辑本人的文章。
     * <p>
     * 更新条件带 user_id，他人文章与已隐藏文章统一返回 CONTENT_NOT_FOUND；计数、作者和创建时间
     * 由更新 SQL 明确排除。
     *
     * @param authentication 当前登录身份。
     * @param id             文章 ID。
     * @param request        可编辑字段：分类、标题、摘要、封面与正文。
     * @return 更新后的文章详情。
     */
    @PutMapping("/articles/{id}")
    public ApiResponse<CommunityDtos.ArticleDetailView> updateArticle(Authentication authentication,
            @PathVariable Long id, @Valid @RequestBody CommunityDtos.CreateArticleRequest request) {
        return ApiResponse.success(articleService.updateArticle(CurrentUser.requireId(authentication), id, request));
    }

    /**
     * 删除本人的文章。
     * <p>
     * 同一事务内级联删除文章评论与互动关系；非本人或已隐藏返回 CONTENT_NOT_FOUND。
     *
     * @param authentication 当前登录身份。
     * @param id             文章 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/articles/{id}")
    public ApiResponse<Void> deleteArticle(Authentication authentication, @PathVariable Long id) {
        articleService.deleteArticle(CurrentUser.requireId(authentication), id);
        return ApiResponse.success(null);
    }

    /**
     * 公开读取动态或文章的统一评论。
     * <p>
     * 一级评论与其直接回复平铺返回并按创建时间正序排列，不做树形组装；目标不存在或已隐藏
     * 返回 CONTENT_NOT_FOUND。
     *
     * @param query          分页参数。
     * @param targetType     评论目标类型：POST 或 ARTICLE。
     * @param targetId       目标内容 ID。
     * @param authentication 可选身份，用于回填是否本人评论。
     * @return 评论列表分页。
     */
    @GetMapping("/comments")
    public ApiResponse<PageResult<CommunityDtos.CommentView>> listComments(@Valid @ModelAttribute PageQuery query,
            @RequestParam CommentTargetType targetType, @RequestParam Long targetId, Authentication authentication) {
        return ApiResponse
                .success(commentService.listComments(query, targetType, targetId, CurrentUser.optionalId(authentication)));
    }

    /**
     * 登录用户发表评论或一级回复。
     * <p>
     * 父评论必须属于同一目标且本身不是回复，只支持一级回复（不支持楼中楼），违反时参数校验失败；
     * 父评论已隐藏返回 CONTENT_NOT_FOUND，目标内容不可见也同样拒绝。
     *
     * @param authentication 当前登录身份。
     * @param request        目标类型与 ID、可选 parentId、评论内容。
     * @return 新评论视图。
     */
    @PostMapping("/comments")
    public ApiResponse<CommunityDtos.CommentView> createComment(Authentication authentication,
            @Valid @RequestBody CommunityDtos.CreateCommentRequest request) {
        return ApiResponse.success(commentService.createComment(CurrentUser.requireId(authentication), request));
    }

    /**
     * 删除本人的评论。
     * <p>
     * 连带删除其直接子回复；非本人评论返回 CONTENT_NOT_FOUND。
     *
     * @param authentication 当前登录身份。
     * @param id             评论 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/comments/{id}")
    public ApiResponse<Void> deleteComment(Authentication authentication, @PathVariable Long id) {
        commentService.deleteComment(CurrentUser.requireId(authentication), id);
        return ApiResponse.success(null);
    }


}
