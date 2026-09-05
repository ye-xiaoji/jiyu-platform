package com.jiyu.auth.web;

import com.jiyu.auth.application.AuthService;
import com.jiyu.common.web.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 登录鉴权接口。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/register")
  public ResponseEntity<ApiResponse<Void>> register(
      @Valid @RequestBody AuthDtos.RegisterRequest request) {
    authService.register(request);
    return ResponseEntity.ok(ApiResponse.success(null));
  }

  @PostMapping("/send-verification-code")
  public ResponseEntity<ApiResponse<Void>> sendCode(
      @Valid @RequestBody AuthDtos.EmailRequest request) {
    authService.sendCode(request.email());
    return ResponseEntity.ok(ApiResponse.success(null));
  }

  @PostMapping("/verify-email")
  public ResponseEntity<ApiResponse<Void>> verify(
      @Valid @RequestBody AuthDtos.VerifyEmailRequest request) {
    authService.verifyEmail(request.email(), request.code());
    return ResponseEntity.ok(ApiResponse.success(null));
  }

  @PostMapping("/login")
  public ResponseEntity<ApiResponse<AuthDtos.TokenResponse>> login(
      @Valid @RequestBody AuthDtos.LoginRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(authService.login(request.identifier(), request.password())));
  }

  @PostMapping("/refresh")
  public ResponseEntity<ApiResponse<AuthDtos.TokenResponse>> refresh(
      @Valid @RequestBody AuthDtos.RefreshRequest request) {
    return ResponseEntity.ok(ApiResponse.success(authService.refresh(request.refreshToken())));
  }

  @PostMapping("/logout")
  public ResponseEntity<ApiResponse<Void>> logout(
      @Valid @RequestBody AuthDtos.RefreshRequest request) {
    authService.logout(request.refreshToken());
    return ResponseEntity.ok(ApiResponse.success(null));
  }

  @GetMapping("/me")
  public ResponseEntity<ApiResponse<AuthDtos.UserView>> me(Authentication authentication) {
    return ResponseEntity.ok(
        ApiResponse.success(authService.me(Long.valueOf(authentication.getName()))));
  }
}
