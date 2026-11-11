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

    @GetMapping("/profile")
    public ApiResponse<MeDtos.ProfileView> profile(Authentication authentication) {
        return ApiResponse.success(meService.profile(CurrentUser.requireId(authentication)));
    }

    @PatchMapping("/profile")
    public ApiResponse<MeDtos.ProfileView> updateProfile(Authentication authentication,
            @Valid @RequestBody MeDtos.UpdateProfileRequest request) {
        return ApiResponse.success(meService.updateProfile(CurrentUser.requireId(authentication), request));
    }

    @PostMapping("/password")
    public ApiResponse<Void> changePassword(Authentication authentication,
            @Valid @RequestBody MeDtos.ChangePasswordRequest request) {
        meService.changePassword(CurrentUser.requireId(authentication), request);
        return ApiResponse.success(null);
    }

    @PostMapping("/email/send-code")
    public ApiResponse<Void> sendEmailCode(Authentication authentication,
            @Valid @RequestBody MeDtos.SendEmailCodeRequest request, HttpServletRequest httpRequest) {
        authService.sendChangeEmailCode(CurrentUser.requireId(authentication), request.newEmail(), request.password(),
                clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    @PatchMapping("/email")
    public ApiResponse<AuthDtos.UserView> changeEmail(Authentication authentication,
            @Valid @RequestBody AuthDtos.ChangeEmailRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.success(authService.changeEmail(CurrentUser.requireId(authentication), request, clientIp(httpRequest)));
    }

    @GetMapping("/posts")
    public ApiResponse<PageResult<com.jiyu.community.dto.CommunityDtos.PostView>> posts(Authentication authentication,
            @Valid @ModelAttribute PageQuery query) {
        return ApiResponse.success(meService.posts(CurrentUser.requireId(authentication), query));
    }

    @GetMapping("/articles")
    public ApiResponse<PageResult<com.jiyu.community.dto.CommunityDtos.ArticleView>> articles(
            Authentication authentication, @Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ArticleCategory category) {
        return ApiResponse.success(meService.articles(CurrentUser.requireId(authentication), query, category));
    }

    @GetMapping("/favorites")
    public ApiResponse<PageResult<MeDtos.FavoriteItemView>> favorites(Authentication authentication,
            @Valid @ModelAttribute PageQuery query, @RequestParam(required = false) FavoriteTargetType targetType) {
        return ApiResponse.success(meService.favorites(CurrentUser.requireId(authentication), query, targetType));
    }

    @GetMapping("/stats")
    public ApiResponse<MeDtos.StatsView> stats(Authentication authentication) {
        return ApiResponse.success(meService.stats(CurrentUser.requireId(authentication)));
    }

    @GetMapping("/purchase-intents")
    public ApiResponse<PageResult<PurchaseIntentDtos.UserView>> purchaseIntents(Authentication authentication,
            @Valid @ModelAttribute PageQuery query) {
        return ApiResponse.success(purchaseIntentService.listMine(CurrentUser.requireId(authentication), query));
    }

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
