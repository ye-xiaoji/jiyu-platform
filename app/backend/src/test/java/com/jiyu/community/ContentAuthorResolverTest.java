package com.jiyu.community;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.jiyu.community.service.ContentAuthorResolver;
import com.jiyu.user.entity.UserDO;
import com.jiyu.user.mapper.UserMapper;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 作者查询只做去重批量读取；缺失用户保留原响应回退。 */
class ContentAuthorResolverTest {
    @Test
    void batchDeduplicatesIdsAndKeepsUnknownFallbackWithoutQueryingEmptyInput() {
        UserMapper mapper = mock(UserMapper.class);
        ContentAuthorResolver resolver = new ContentAuthorResolver(mapper);
        assertThat(resolver.authors(List.of())).isEmpty();
        verifyNoInteractions(mapper);
        UserDO known = new UserDO();
        known.setId(1L);
        known.setUsername("known");
        known.setNickname("已知用户");
        when(mapper.selectBatchIds(Set.of(1L, 2L))).thenReturn(List.of(known));

        var authors = resolver.authors(List.of(1L, 2L, 1L, 2L));

        assertThat(authors).hasSize(2);
        assertThat(authors.get(1L).username()).isEqualTo("known");
        assertThat(authors.get(1L).nickname()).isEqualTo("已知用户");
        assertThat(authors.get(2L).id()).isEqualTo(2L);
        assertThat(authors.get(2L).username()).isEqualTo("unknown");
        assertThat(authors.get(2L).nickname()).isEqualTo("未知用户");
        verify(mapper).selectBatchIds(Set.of(1L, 2L));
        verifyNoMoreInteractions(mapper);
    }
}
