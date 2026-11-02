package com.jiyu.product.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jiyu.product.entity.CategoryDO;
import com.jiyu.product.mapper.CategoryMapper;
import com.jiyu.product.dto.ProductDtos;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 分类只读用例。
 */
@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryMapper categoryMapper;

    /**
     * 返回启用分类，按展示顺序稳定排序。
     */
    public List<ProductDtos.CategoryView> listEnabled() {
        return categoryMapper.selectList(Wrappers.<CategoryDO>query().eq("status", "ENABLED").orderByAsc("sort", "id"))
                .stream()
                .map(category -> new ProductDtos.CategoryView(category.getId(), category.getName(), category.getSort()))
                .toList();
    }
}
