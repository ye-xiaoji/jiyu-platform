package com.jiyu.product.controller;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageResult;
import com.jiyu.product.dto.ProductDtos;
import com.jiyu.product.dto.ProductQuery;
import com.jiyu.product.service.ProductQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import com.jiyu.common.security.CurrentUser;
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
     * <p>
     * 只返回 ON_SALE 商品，支持分类（含多分类）、品牌、关键词、价格区间、库存档位与排序；
     * 库存只按 StockLevel 档位输出，不暴露具体库存数。匿名可访问，登录用户额外得到收藏态。
     *
     * @param query          筛选与分页参数；价格下限高于上限时参数校验返回 400。
     * @param authentication 可选身份，仅用于回填当前用户是否已收藏。
     * @return 商品列表分页，金额单位为分。
     */
    @GetMapping
    public ApiResponse<PageResult<ProductDtos.ProductListView>> page(@Valid @ModelAttribute ProductQuery query,
            Authentication authentication) {
        return ApiResponse.success(productQueryService.page(query, CurrentUser.optionalId(authentication)));
    }

    /**
     * 查询商品详情。
     * <p>
     * 仅上架商品可见：下架与不存在统一返回 PRODUCT_NOT_FOUND，避免暴露下架商品是否存在；
     * SKU 只返回启用项。
     *
     * @param id             商品 ID。
     * @param authentication 可选身份，仅用于回填收藏态。
     * @return 商品详情，含启用 SKU、参数、收藏数与收藏状态；金额单位为分。
     */
    @GetMapping("/{id}")
    public ApiResponse<ProductDtos.ProductDetailView> detail(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(productQueryService.detail(id, CurrentUser.optionalId(authentication)));
    }

}
