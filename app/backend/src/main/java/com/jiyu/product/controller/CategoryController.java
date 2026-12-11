package com.jiyu.product.controller;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.product.dto.ProductDtos;
import com.jiyu.product.service.CategoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公开商品分类接口。
 */
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;

    /**
     * 返回启用分类。
     * <p>
     * 只查询启用状态的分类，供商城导航与列表筛选复用；匿名可访问。
     *
     * @return 启用分类列表。
     */
    @GetMapping
    public ApiResponse<List<ProductDtos.CategoryView>> list() {
        return ApiResponse.success(categoryService.listEnabled());
    }
}
