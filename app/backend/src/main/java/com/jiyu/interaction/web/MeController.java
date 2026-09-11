package com.jiyu.interaction.web;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.domain.ArticleCategory;
import com.jiyu.intent.application.PurchaseIntentService;
import com.jiyu.intent.web.PurchaseIntentDtos;
import com.jiyu.interaction.application.MeService;
import com.jiyu.interaction.domain.FavoriteTargetType;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 当前登录用户的个人中心接口，路由默认受 SecurityConfig 的 authenticated 约束。 */
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {
  private final MeService meService;
  private final PurchaseIntentService purchaseIntentService;

  @GetMapping("/profile")
  public ApiResponse<MeDtos.ProfileView> profile(Authentication authentication) {
    return ApiResponse.success(meService.profile(userId(authentication)));
  }

  @PatchMapping("/profile")
  public ApiResponse<MeDtos.ProfileView> updateProfile(
      Authentication authentication, @Valid @RequestBody MeDtos.UpdateProfileRequest request) {
    return ApiResponse.success(meService.updateProfile(userId(authentication), request));
  }

  @PostMapping("/password")
  public ApiResponse<Void> changePassword(
      Authentication authentication, @Valid @RequestBody MeDtos.ChangePasswordRequest request) {
    meService.changePassword(userId(authentication), request);
    return ApiResponse.success(null);
  }

  @GetMapping("/posts")
  public ApiResponse<PageResult<com.jiyu.community.web.CommunityDtos.PostView>> posts(
      Authentication authentication, @Valid @ModelAttribute PageQuery query) {
    return ApiResponse.success(meService.posts(userId(authentication), query));
  }

  @GetMapping("/articles")
  public ApiResponse<PageResult<com.jiyu.community.web.CommunityDtos.ArticleView>> articles(
      Authentication authentication,
      @Valid @ModelAttribute PageQuery query,
      @RequestParam(required = false) ArticleCategory category) {
    return ApiResponse.success(meService.articles(userId(authentication), query, category));
  }

  @GetMapping("/favorites")
  public ApiResponse<PageResult<MeDtos.FavoriteItemView>> favorites(
      Authentication authentication,
      @Valid @ModelAttribute PageQuery query,
      @RequestParam(required = false) FavoriteTargetType targetType) {
    return ApiResponse.success(meService.favorites(userId(authentication), query, targetType));
  }

  @GetMapping("/stats")
  public ApiResponse<MeDtos.StatsView> stats(Authentication authentication) {
    return ApiResponse.success(meService.stats(userId(authentication)));
  }

  @GetMapping("/purchase-intents")
  public ApiResponse<PageResult<PurchaseIntentDtos.UserView>> purchaseIntents(
      Authentication authentication, @Valid @ModelAttribute PageQuery query) {
    return ApiResponse.success(purchaseIntentService.listMine(userId(authentication), query));
  }

  private Long userId(Authentication authentication) {
    return Long.valueOf(authentication.getName());
  }
}
