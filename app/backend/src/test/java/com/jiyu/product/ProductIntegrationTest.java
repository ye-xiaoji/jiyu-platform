package com.jiyu.product;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jiyu.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 商品目录公开读接口集成测试；测试数据独立插入，不依赖 V4 种子行数。
 */
@AutoConfigureMockMvc
class ProductIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String suffix;
    private long categoryId;
    private long disabledCategoryId;
    private long onSaleId;
    private long offShelfId;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        categoryId = insertCategory("测试分类-" + suffix, 1, "ENABLED");
        disabledCategoryId = insertCategory("隐藏分类-" + suffix, 2, "DISABLED");
        onSaleId = insertProduct("测试商品-" + suffix, "测试副标题", "TestBrand", categoryId, 100, "ON_SALE");
        offShelfId = insertProduct("下架商品-" + suffix, "不可见", "TestBrand", categoryId, 999, "OFF_SHELF");
        insertProduct("隐藏分类商品-" + suffix, "不可见", "TestBrand", disabledCategoryId, 10, "ON_SALE");
        insertSku(onSaleId, "无货", 1000, 0, "ENABLED");
        insertSku(onSaleId, "紧张1", 2000, 1, "ENABLED");
        insertSku(onSaleId, "紧张10", 3000, 10, "ENABLED");
        insertSku(onSaleId, "充足", 4000, 150, "ENABLED");
        insertSku(onSaleId, "禁用", 9999, 30, "DISABLED");
        insertSku(offShelfId, "下架规格", 1000, 30, "ENABLED");
        for (int stock : new int[] { 0, 1, 10, 11 }) {
            long boundaryProduct = insertProduct("边界商品-" + stock + "-" + suffix, "库存边界", "BoundaryBrand", categoryId,
                    stock, "ON_SALE");
            insertSku(boundaryProduct, "边界规格", 500 + stock, stock, "ENABLED");
        }
    }

    @Test
    void categoriesListEnabledAndProductsFilterSortDetailWithoutStockLeak() throws Exception {
        mockMvc.perform(get("/api/categories")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + categoryId + ")].name").value("测试分类-" + suffix))
                .andExpect(jsonPath("$.data[?(@.id == " + disabledCategoryId + ")]").isEmpty());
        mockMvc.perform(get("/api/products").param("brand", "TestBrand").param("keyword", suffix)
                .param("categoryId", String.valueOf(categoryId)).param("sort", "price_asc")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value(onSaleId))
                .andExpect(jsonPath("$.data.items[0].stockLevel").value("SUFFICIENT"))
                .andExpect(jsonPath("$.data.items[0].priceMinCents").value(1000))
                .andExpect(jsonPath("$.data.items[0].priceMaxCents").value(4000))
                .andExpect(jsonPath("$.data.items[0].stock").doesNotExist());
        mockMvc.perform(get("/api/products").param("minPriceCents", "1000").param("maxPriceCents", "4000")
                .param("keyword", suffix).param("sort", "sales")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].sales").value(100));
        mockMvc.perform(get("/api/products").param("stockLevel", "OUT_OF_STOCK").param("keyword", suffix))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(1));
        mockMvc.perform(get("/api/products").param("stockLevel", "LOW").param("keyword", suffix))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(2));
        mockMvc.perform(get("/api/products").param("stockLevel", "SUFFICIENT").param("keyword", suffix))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(2));
        mockMvc.perform(get("/api/products").param("page", "0")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/products").param("size", "51")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/products").param("sort", "sales;drop table product"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(get("/api/products/" + onSaleId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.skus.length()").value(4))
                .andExpect(jsonPath("$.data.skus[0].spec").isMap())
                .andExpect(jsonPath("$.data.skus[0].maxBuyQty").value(0))
                .andExpect(jsonPath("$.data.skus[1].maxBuyQty").value(10))
                .andExpect(jsonPath("$.data.skus[2].maxBuyQty").value(10))
                .andExpect(jsonPath("$.data.skus[3].maxBuyQty").value(99))
                .andExpect(jsonPath("$.data.images").isArray()).andExpect(jsonPath("$.data.params").isMap())
                .andExpect(jsonPath("$.data.skus[0].stock").doesNotExist());
        mockMvc.perform(get("/api/products/" + offShelfId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        mockMvc.perform(get("/api/products").param("stockLevel", "FULL")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void recommendedPaginationShouldKeepTotalsSkuAggregationAndUnavailableRowsExcluded() throws Exception {
        long noSkuId = insertProduct("无规格-" + suffix, "聚合边界", "TestBrand", categoryId, 0, "ON_SALE");
        long disabledSkuId = insertProduct("仅禁用规格-" + suffix, "聚合边界", "TestBrand", categoryId, 0, "ON_SALE");
        insertSku(disabledSkuId, "禁用", 9999, 30, "DISABLED");
        jdbcTemplate.update("UPDATE product SET recommended=TRUE WHERE id IN (?, ?, ?, ?) OR category_id=?", onSaleId,
                noSkuId, disabledSkuId, offShelfId, disabledCategoryId);

        mockMvc.perform(get("/api/products").param("categoryId", String.valueOf(categoryId)).param("keyword", suffix)
                .param("sort", "recommended").param("page", "1").param("size", "2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK")).andExpect(jsonPath("$.data.total").value(7))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].id").value(disabledSkuId))
                .andExpect(jsonPath("$.data.items[0].priceMinCents").value(nullValue()))
                .andExpect(jsonPath("$.data.items[0].priceMaxCents").value(nullValue()))
                .andExpect(jsonPath("$.data.items[0].stockLevel").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.data.items[1].id").value(noSkuId));
        mockMvc.perform(get("/api/products").param("categoryId", String.valueOf(categoryId)).param("keyword", suffix)
                .param("sort", "recommended").param("page", "2").param("size", "2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(7)).andExpect(jsonPath("$.data.items[0].id").value(onSaleId))
                .andExpect(jsonPath("$.data.items[0].priceMinCents").value(1000))
                .andExpect(jsonPath("$.data.items[0].priceMaxCents").value(4000))
                .andExpect(jsonPath("$.data.items[0].stockLevel").value("SUFFICIENT"));

        mockMvc.perform(get("/api/products").param("categoryId", String.valueOf(categoryId)).param("keyword", suffix)
                .param("sort", "recommended").param("minPriceCents", "1000").param("maxPriceCents", "4000")
                .param("stockLevel", "SUFFICIENT")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1)).andExpect(jsonPath("$.data.items[0].id").value(onSaleId));
    }

    @Test
    void categoryGroupShouldFilterBeforeSortingAndPagination() throws Exception {
        long secondCategory = insertCategory("子分类-" + suffix, 3, "ENABLED");
        long outsideCategory = insertCategory("其他分类-" + suffix, 4, "ENABLED");
        long cheap = insertProduct("低价-" + suffix, "汇总", "GroupBrand", categoryId, 1, "ON_SALE");
        long middle = insertProduct("中价-" + suffix, "汇总", "GroupBrand", secondCategory, 2, "ON_SALE");
        long expensive = insertProduct("高价-" + suffix, "汇总", "GroupBrand", secondCategory, 3, "ON_SALE");
        insertSku(cheap, "标准", 100, 11, "ENABLED");
        insertSku(middle, "标准", 200, 11, "ENABLED");
        insertSku(expensive, "标准", 300, 11, "ENABLED");
        insertProduct("不在组内-" + suffix, "汇总", "GroupBrand", outsideCategory, 99, "ON_SALE");
        insertProduct("禁用分类-" + suffix, "汇总", "GroupBrand", disabledCategoryId, 99, "ON_SALE");
        insertProduct("组内下架-" + suffix, "汇总", "GroupBrand", categoryId, 99, "OFF_SHELF");
        String groupIds = categoryId + "," + secondCategory + "," + disabledCategoryId;

        mockMvc.perform(get("/api/products").param("categoryIds", groupIds).param("brand", "GroupBrand")
                .param("keyword", suffix).param("sort", "price_asc").param("size", "2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3)).andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].id").value(cheap))
                .andExpect(jsonPath("$.data.items[1].id").value(middle));
        mockMvc.perform(get("/api/products").param("categoryIds", groupIds).param("brand", "GroupBrand")
                .param("keyword", suffix).param("sort", "price_asc").param("page", "2").param("size", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(expensive));
        mockMvc.perform(get("/api/products").param("categoryIds", groupIds).param("brand", "GroupBrand")
                .param("keyword", suffix).param("sort", "recommended")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.items[0].id").value(expensive));
        mockMvc.perform(get("/api/products").param("categoryIds", groupIds).param("brand", "GroupBrand")
                .param("keyword", suffix).param("stockLevel", "SUFFICIENT").param("maxPriceCents", "200"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2));
        mockMvc.perform(get("/api/products").param("categoryIds", "0")).andExpect(status().isBadRequest());
    }

    private long insertCategory(String name, int sort, String status) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO product_category(name, sort, status) VALUES (?, ?, ?) RETURNING id", Long.class, name,
                sort, status);
    }

    private long insertProduct(String title, String subtitle, String brand, long category, int sales, String status) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO product(title, subtitle, brand, category_id, cover_url, sales, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class, title, subtitle, brand, category, "https://example.com/test.png", sales, status);
    }

    private void insertSku(long product, String label, int price, int stock, String status) {
        jdbcTemplate.update(
                "INSERT INTO product_sku(product_id, spec_label, spec, price_cents, stock, status) "
                        + "VALUES (?, ?, ?::jsonb, ?, ?, ?)",
                product, label, "{\"label\":\"" + label + "\"}", price, stock, status);
    }
}
