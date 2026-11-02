package com.jiyu.product.controller;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageResult;
import com.jiyu.product.dto.ProductDtos;
import com.jiyu.product.dto.ProductQuery;
import com.jiyu.product.service.ProductQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公开商品目录接口，只提供读操作。
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductQueryService productQueryService;

    /**
     * 分页查询上架商品。
     */
    @GetMapping
    public ApiResponse<PageResult<ProductDtos.ProductListView>> page(@Valid @ModelAttribute ProductQuery query,
            Authentication authentication) {
        return ApiResponse.success(productQueryService.page(query, optionalUserId(authentication)));
    }

    /**
     * 查询商品详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<ProductDtos.ProductDetailView> detail(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(productQueryService.detail(id, optionalUserId(authentication)));
    }

    private Long optionalUserId(Authentication authentication) {
        return authentication == null ? null : Long.valueOf(authentication.getName());
    }
}
