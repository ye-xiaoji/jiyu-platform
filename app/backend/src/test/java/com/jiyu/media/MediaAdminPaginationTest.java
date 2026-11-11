package com.jiyu.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.jiyu.common.web.PageQuery;
import com.jiyu.media.config.MediaProperties;
import com.jiyu.media.entity.MediaFileDO;
import com.jiyu.media.enums.MediaType;
import com.jiyu.media.mapper.MediaFileMapper;
import com.jiyu.media.service.MediaService;
import com.jiyu.media.storage.MediaStorage;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

/** 验证分页只装配当前页，空页不触发引用和作者查询。 */
class MediaAdminPaginationTest {
    @Test
    void onlyPageRowsAreEnrichedWithoutLoadingAllActiveMedia() {
        MediaFileMapper mapper = mock(MediaFileMapper.class);
        var references = mock(com.jiyu.media.mapper.MediaReferenceMapper.class);
        MediaService service = new MediaService(mapper, references, mock(MediaStorage.class), new MediaProperties(),
                mock(PlatformTransactionManager.class));
        MediaFileDO row = new MediaFileDO();
        row.setId(42L);
        row.setOwnerId(7L);
        row.setMediaType(MediaType.IMAGE);
        when(mapper.countAdmin(MediaType.IMAGE, true)).thenReturn(101L);
        when(mapper.selectAdminPage(4L, 2, MediaType.IMAGE, true, "created_asc")).thenReturn(List.of(row));
        when(references.selectReferencesByMediaIds(List.of(42L))).thenReturn(List.of());
        when(mapper.selectOwnerUsernames(List.of(7L))).thenReturn(List.of());

        var result = service.listAdmin(new PageQuery(3, 2), MediaType.IMAGE, true, "created_asc");
        assertThat(result.total()).isEqualTo(101);
        assertThat(result.items()).hasSize(1);
        assertThat(result.items().getFirst().orphan()).isTrue();
        var ordered = inOrder(mapper, references);
        ordered.verify(mapper).countAdmin(MediaType.IMAGE, true);
        ordered.verify(mapper).selectAdminPage(4L, 2, MediaType.IMAGE, true, "created_asc");
        ordered.verify(references).selectReferencesByMediaIds(List.of(42L));
        ordered.verify(references).selectCountsByMediaIds(List.of(42L));
        ordered.verify(mapper).selectOwnerUsernames(List.of(7L));
        verifyNoMoreInteractions(mapper, references);
    }

    @Test
    void emptyPageDoesNotQueryReferencesOrOwners() {
        MediaFileMapper mapper = mock(MediaFileMapper.class);
        var references = mock(com.jiyu.media.mapper.MediaReferenceMapper.class);
        MediaService service = new MediaService(mapper, references, mock(MediaStorage.class), new MediaProperties(),
                mock(PlatformTransactionManager.class));
        when(mapper.countAdmin(null, null)).thenReturn(3L);
        when(mapper.selectAdminPage(8L, 2, null, null, null)).thenReturn(List.of());
        var result = service.listAdmin(new PageQuery(5, 2), null, null, null);
        assertThat(result.total()).isEqualTo(3);
        assertThat(result.items()).isEmpty();
        verify(mapper).countAdmin(null, null);
        verify(mapper).selectAdminPage(8L, 2, null, null, null);
        verifyNoMoreInteractions(mapper, references);
    }
}