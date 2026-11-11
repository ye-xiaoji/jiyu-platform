package com.jiyu.interaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.jiyu.community.mapper.ArticleMapper;
import com.jiyu.community.mapper.PostMapper;
import com.jiyu.community.service.ArticleCounterService;
import com.jiyu.community.service.PostCounterService;
import com.jiyu.product.mapper.ProductMapper;
import com.jiyu.product.mapper.ProductSkuMapper;
import com.jiyu.product.service.ProductAvailabilityService;
import org.junit.jupiter.api.Test;

/** 内容并发删除后，读取互动计数仍返回零。 */
class MissingTargetCounterTest {
    @Test
    void missingPostHasZeroLikeAndFavoriteCounts() {
        PostMapper mapper = mock(PostMapper.class);
        when(mapper.selectById(1L)).thenReturn(null);
        PostCounterService service = new PostCounterService(mapper);

        assertThat(service.likeCount(1L)).isZero();
        assertThat(service.favoriteCount(1L)).isZero();
    }

    @Test
    void missingArticleHasZeroLikeAndFavoriteCounts() {
        ArticleMapper mapper = mock(ArticleMapper.class);
        when(mapper.selectById(1L)).thenReturn(null);
        ArticleCounterService service = new ArticleCounterService(mapper);

        assertThat(service.likeCount(1L)).isZero();
        assertThat(service.favoriteCount(1L)).isZero();
    }

    @Test
    void missingProductHasZeroFavoriteCount() {
        ProductMapper mapper = mock(ProductMapper.class);
        when(mapper.selectById(1L)).thenReturn(null);
        ProductAvailabilityService service = new ProductAvailabilityService(mapper, mock(ProductSkuMapper.class));

        assertThat(service.favoriteCount(1L)).isZero();
    }
}
