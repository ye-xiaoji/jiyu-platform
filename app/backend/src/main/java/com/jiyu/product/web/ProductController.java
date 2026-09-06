package com.jiyu.product.web;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.product.application.ProductQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 公开商品目录接口，只提供读操作。 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {
  private final ProductQueryService productQueryService;

  /** 分页查询上架商品。 */
  @GetMapping
  public ResponseEntity<ApiResponse<ProductDtos.ProductPageView>> page(
      @Valid @ModelAttribute ProductQuery query) {
    return ResponseEntity.ok(ApiResponse.success(productQueryService.page(query)));
  }

  /** 查询商品详情。 */
  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<ProductDtos.ProductDetailView>> detail(@PathVariable Long id) {
    return ResponseEntity.ok(ApiResponse.success(productQueryService.detail(id)));
  }
}
