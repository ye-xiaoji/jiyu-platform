package com.jiyu.interaction.controller;
import com.jiyu.interaction.dto.MeDtos;

import com.jiyu.auth.service.AuthService;
import com.jiyu.auth.dto.AuthDtos;
import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.enums.ArticleCategory;
import com.jiyu.intent.service.PurchaseIntentService;
import com.jiyu.intent.dto.PurchaseIntentDtos;
import com.jiyu.interaction.service.MeService;
import com.jiyu.interaction.enums.FavoriteTargetType;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import com.jiyu.common.security.CurrentUser;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录用户的个人中心接口，路由默认受 SecurityConfig 的 authenticated 约束。
 */
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
@Validated
public class MeController {
    private final MeService meService;
    private final PurchaseIntentService purchaseIntentService;
    private final AuthService authService;

    /**
     * 读取当前用户资料。
     * <p>
     * 用户不存在或已删除返回 AUTH_REQUIRED，已禁用返回 ACCOUNT_DISABLED。
     *
     * @param authentication 当前登录身份。
     * @return 资料视图，含昵称、头像、简介、技术方向与账号状态。
     */
    @GetMapping("/profile")
    public ApiResponse<MeDtos.ProfileView> profile(Authentication authentication) {
        return ApiResponse.success(meService.profile(CurrentUser.requireId(authentication)));
    }

    /**
     * 局部更新当前用户资料。
     * <p>
     * 字段为 null 表示沿用原值，techDirection 传空串表示清除；头像只接受 http(s) 地址或站内
     * /api/media/{id}，其他值参数校验失败。保存后同步用户头像的媒体引用关系，供删除保护使用。
     *
     * @param authentication 当前登录身份。
     * @param request        昵称、头像、简介与技术方向，允许部分提交。
     * @return 更新后的资料视图。
     */
    @PatchMapping("/profile")
    public ApiResponse<MeDtos.ProfileView> updateProfile(Authentication authentication,
            @Valid @RequestBody MeDtos.UpdateProfileRequest request) {
        return ApiResponse.success(meService.updateProfile(CurrentUser.requireId(authentication), request));
    }

    /**
     * 修改当前用户密码。
     * <p>
     * 先校验旧密码，不匹配返回 CREDENTIALS_INVALID；新密码需满足长度与字母数字组合的复杂度要求。
     * 修改成功后吊销该用户全部 Refresh Token，旧会话无法再刷新出新访问令牌。
     *
     * @param authentication 当前登录身份。
     * @param request        旧密码与新密码。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PostMapping("/password")
    public ApiResponse<Void> changePassword(Authentication authentication,
            @Valid @RequestBody MeDtos.ChangePasswordRequest request) {
        meService.changePassword(CurrentUser.requireId(authentication), request);
        return ApiResponse.success(null);
    }

    /**
     * 向新邮箱发送换绑验证码。
     * <p>
     * 先校验当前密码，避免被盗会话被当作开放发信机；新邮箱与当前邮箱相同返回 EMAIL_UNCHANGED，
     * 密码错误返回 CREDENTIALS_INVALID。实际发送受冷却与次数限制。
     *
     * @param authentication 当前登录身份。
     * @param request        新邮箱与当前密码。
     * @param httpRequest    用于取客户端 IP 做限流与审计。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PostMapping("/email/send-code")
    public ApiResponse<Void> sendEmailCode(Authentication authentication,
            @Valid @RequestBody MeDtos.SendEmailCodeRequest request, HttpServletRequest httpRequest) {
        authService.sendChangeEmailCode(CurrentUser.requireId(authentication), request.newEmail(), request.password(),
                clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    /**
     * 校验验证码并完成邮箱换绑。
     * <p>
     * 需要同时通过当前密码、新邮箱未被占用与 CHANGE_EMAIL 验证码三道校验：密码错误返回
     * CREDENTIALS_INVALID，邮箱已被他人使用返回 EMAIL_TAKEN，与原邮箱相同返回 EMAIL_UNCHANGED。
     * 换绑成功后吊销该用户全部 Refresh Token，未验证账号同时被激活。
     *
     * @param authentication 当前登录身份。
     * @param request        新邮箱、当前密码与验证码。
     * @param httpRequest    用于取客户端 IP 做限流与审计。
     * @return 换绑后的用户视图。
     */
    @PatchMapping("/email")
    public ApiResponse<AuthDtos.UserView> changeEmail(Authentication authentication,
            @Valid @RequestBody AuthDtos.ChangeEmailRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.success(authService.changeEmail(CurrentUser.requireId(authentication), request, clientIp(httpRequest)));
    }

    /**
     * 分页读取本人发布的动态。
     * <p>
     * 只返回未隐藏的动态，按最新排序；管理员隐藏后不再出现在本人列表中。
     *
     * @param authentication 当前登录身份。
     * @param query          分页参数。
     * @return 动态列表分页。
     */
    @GetMapping("/posts")
    public ApiResponse<PageResult<com.jiyu.community.dto.CommunityDtos.PostView>> posts(Authentication authentication,
            @Valid @ModelAttribute PageQuery query) {
        return ApiResponse.success(meService.posts(CurrentUser.requireId(authentication), query));
    }

    /**
     * 分页读取本人发布的文章。
     * <p>
     * 只返回未隐藏的文章，可按分类筛选。
     *
     * @param authentication 当前登录身份。
     * @param query          分页参数。
     * @param category       可选文章分类。
     * @return 文章列表分页。
     */
    @GetMapping("/articles")
    public ApiResponse<PageResult<com.jiyu.community.dto.CommunityDtos.ArticleView>> articles(
            Authentication authentication, @Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ArticleCategory category) {
        return ApiResponse.success(meService.articles(CurrentUser.requireId(authentication), query, category));
    }

    /**
     * 分页读取本人收藏。
     * <p>
     * 可按目标类型（商品、动态、文章）过滤；返回收藏时间与目标标题、封面快照。
     *
     * @param authentication 当前登录身份。
     * @param query          分页参数。
     * @param targetType     可选收藏目标类型。
     * @return 收藏列表分页。
     */
    @GetMapping("/favorites")
    public ApiResponse<PageResult<MeDtos.FavoriteItemView>> favorites(Authentication authentication,
            @Valid @ModelAttribute PageQuery query, @RequestParam(required = false) FavoriteTargetType targetType) {
        return ApiResponse.success(meService.favorites(CurrentUser.requireId(authentication), query, targetType));
    }

    /**
     * 读取个人统计。
     * <p>
     * 动态数与文章数只统计未隐藏内容；收藏数与获赞数来自互动关系表。
     *
     * @param authentication 当前登录身份。
     * @return 动态数、文章数、收藏数与获赞数。
     */
    @GetMapping("/stats")
    public ApiResponse<MeDtos.StatsView> stats(Authentication authentication) {
        return ApiResponse.success(meService.stats(CurrentUser.requireId(authentication)));
    }

    /**
     * 分页读取本人提交的购买意愿。
     * <p>
     * 返回包含已撤回记录在内的全部意向，用于个人中心查看与撤回。
     *
     * @param authentication 当前登录身份。
     * @param query          分页参数。
     * @return 购买意愿分页。
     */
    @GetMapping("/purchase-intents")
    public ApiResponse<PageResult<PurchaseIntentDtos.UserView>> purchaseIntents(Authentication authentication,
            @Valid @ModelAttribute PageQuery query) {
        return ApiResponse.success(purchaseIntentService.listMine(CurrentUser.requireId(authentication), query));
    }

    /**
     * 分页读取本人发表的评论。
     * <p>
     * 排序只接受 created_desc / created_asc；目标内容被删除时评论仍然保留，通过 targetExists=false
     * 标记，由前端决定展示方式。
     *
     * @param authentication 当前登录身份。
     * @param query          分页参数。
     * @param sort           排序：created_desc（最新）或 created_asc（最早）。
     * @return 评论列表分页，含目标标题与是否存在。
     */
    @GetMapping("/comments")
    public ApiResponse<PageResult<MeDtos.CommentView>> comments(Authentication authentication,
            @Valid @ModelAttribute PageQuery query,
            @RequestParam(defaultValue = "created_desc") @jakarta.validation.constraints.Pattern(regexp = "created_desc|created_asc") String sort) {
        return ApiResponse.success(meService.comments(CurrentUser.requireId(authentication), query, sort));
    }


    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }
}
