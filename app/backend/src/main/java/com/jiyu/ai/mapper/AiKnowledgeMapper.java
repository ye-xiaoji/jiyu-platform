package com.jiyu.ai.mapper;

import com.jiyu.ai.projection.ProductSearchRow;
import com.jiyu.ai.projection.ArticleSearchRow;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * AI 固定 SQL 召回接口；只查询公开商品和可见文章，不接受模型生成的查询。
 */
@Mapper
public interface AiKnowledgeMapper {
    List<ProductSearchRow> searchProducts(@Param("keywords") List<String> keywords);

    ProductSearchRow findProduct(@Param("id") Long id);

    List<ArticleSearchRow> searchArticles(@Param("keywords") List<String> keywords);
}
