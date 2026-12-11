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

    /**
     * 管理端分页查询商品。
     * <p>
     * 不过滤上架状态，可按分类、商品状态与推荐标记筛选；结果包含库存原值、SKU 数量与
     * version，供编辑页回填并做乐观锁提交。
     *
     * @param query       分页参数。
     * @param categoryId  可选分类筛选。
     * @param status      可选商品状态筛选。
     * @param recommended 可选推荐标记筛选。
     * @return 商品分页，金额单位为分。
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminProductDtos.ProductListView>> page(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) Long categoryId, @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) Boolean recommended) {
        return ApiResponse.success(service.page(query, categoryId, status, recommended));
    }

    /**
     * 查询商品详情（管理端）。
     * <p>
     * 与用户端不同，这里返回全部 SKU（含停用）并携带 version，供编辑页做乐观锁回写；
     * 商品不存在返回 PRODUCT_NOT_FOUND。
     *
     * @param id 商品 ID。
     * @return 商品详情与全部 SKU，金额单位为分。
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminProductDtos.ProductDetailView> detail(@PathVariable Long id) {
        return ApiResponse.success(service.detail(id));
    }

    /**
     * 全量更新商品基础信息与上架状态。
     * <p>
     * 以请求中的 version 做乐观锁：版本不一致返回 VERSION_CONFLICT；内容与当前完全一致时
     * 返回参数校验错误（商品内容未发生变化）；分类不存在返回 PRODUCT_NOT_FOUND。
     *
     * @param id      商品 ID。
     * @param request 商品全量字段与客户端持有的 version。
     * @return 更新后的商品详情。
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminProductDtos.ProductDetailView> update(@PathVariable Long id,
            @Valid @RequestBody AdminProductDtos.UpdateProductRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    /**
     * 设置或取消商品推荐标记。
     * <p>
     * 只改动推荐字段，同样以 version 做乐观锁；当 version 与目标值都未变化时按幂等处理，
     * 直接返回当前详情而不报冲突。
     *
     * @param id      商品 ID。
     * @param request 目标推荐值与客户端持有的 version。
     * @return 更新后的商品详情。
     */
    @PatchMapping("/{id}/recommendation")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminProductDtos.ProductDetailView> updateRecommendation(@PathVariable Long id,
            @Valid @RequestBody AdminProductDtos.RecommendationRequest request) {
        return ApiResponse.success(service.updateRecommendation(id, request));
    }

    /**
     * 查询商品的全部 SKU。
     * <p>
     * 管理端视角：包含已停用 SKU，按 ID 升序返回；商品不存在返回 PRODUCT_NOT_FOUND。
     *
     * @param id 商品 ID。
     * @return SKU 列表，价格单位为分。
     */
    @GetMapping("/{id}/skus")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<AdminProductDtos.SkuView>> skus(@PathVariable Long id) {
        return ApiResponse.success(service.skus(id));
    }

    /**
     * 更新单个 SKU 的规格、价格、库存与启用状态。
     * <p>
     * SKU 必须属于该商品，否则返回 SKU_UNAVAILABLE；version 冲突返回 VERSION_CONFLICT。
     * 价格与库存直接影响下单扣减和前台展示，冲突时不静默重试。
     *
     * @param productId 商品 ID。
     * @param skuId     SKU ID。
     * @param request   SKU 字段与客户端持有的 version。
     * @return 更新后的 SKU。
     */
    @PutMapping("/{productId}/skus/{skuId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminProductDtos.SkuView> updateSku(@PathVariable Long productId, @PathVariable Long skuId,
            @Valid @RequestBody AdminProductDtos.UpdateSkuRequest request) {
        return ApiResponse.success(service.updateSku(productId, skuId, request));
    }
}
