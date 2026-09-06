package com.jiyu.product.web;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.product.application.CategoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 公开商品分类接口。 */
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {
  private final CategoryService categoryService;

  /** 返回启用分类。 */
  @GetMapping
  public ResponseEntity<ApiResponse<List<ProductDtos.CategoryView>>> list() {
    return ResponseEntity.ok(ApiResponse.success(categoryService.listEnabled()));
  }
}
