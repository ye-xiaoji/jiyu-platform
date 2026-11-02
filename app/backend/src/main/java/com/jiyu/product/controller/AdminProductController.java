package com.jiyu.product.controller;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.product.dto.AdminProductDtos;
import com.jiyu.product.service.AdminProductService;
import com.jiyu.product.enums.ProductStatus;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端商品与 SKU 接口；只允许 ADMIN 维护，不暴露任何删除动作。
 */
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class AdminProductController {
    private final AdminProductService service;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminProductDtos.ProductListView>> page(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) Long categoryId, @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) Boolean recommended) {
        return ApiResponse.success(service.page(query, categoryId, status, recommended));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminProductDtos.ProductDetailView> detail(@PathVariable Long id) {
        return ApiResponse.success(service.detail(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminProductDtos.ProductDetailView> update(@PathVariable Long id,
            @Valid @RequestBody AdminProductDtos.UpdateProductRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/recommendation")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminProductDtos.ProductDetailView> updateRecommendation(@PathVariable Long id,
            @Valid @RequestBody AdminProductDtos.RecommendationRequest request) {
        return ApiResponse.success(service.updateRecommendation(id, request));
    }

    @GetMapping("/{id}/skus")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<AdminProductDtos.SkuView>> skus(@PathVariable Long id) {
        return ApiResponse.success(service.skus(id));
    }

    @PutMapping("/{productId}/skus/{skuId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminProductDtos.SkuView> updateSku(@PathVariable Long productId, @PathVariable Long skuId,
            @Valid @RequestBody AdminProductDtos.UpdateSkuRequest request) {
        return ApiResponse.success(service.updateSku(productId, skuId, request));
    }
}
