package com.jiyu.ai.projection;

import lombok.Data;

/**
 * 商品召回的最小事实投影，不携带库存原值或用户隐私。
 */
@Data
public class ProductSearchRow {
    private Long id;
    private String title;
    private String brand;
    private String categoryName;
    private Long priceCents;
    private Boolean recommended;
    private String status;
}
