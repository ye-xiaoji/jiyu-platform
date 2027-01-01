package com.jiyu.media;

import static org.mockito.Mockito.*;
import com.jiyu.media.mapper.MediaReferenceMapper;
import com.jiyu.media.service.MediaReferenceService;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 覆盖提取、去重和 URL 精确匹配，防止编号前缀或前导零误判。 */
class MediaReferenceServiceTest {
    @Test
    void extractionKeepsNumericBoundaryDeduplicatesAndReplaces() {
        var mapper = mock(MediaReferenceMapper.class);
        var service = new MediaReferenceService(mapper);
        service.syncPost(1L, List.of("/api/media/80060", "/api/media/80060", "/api/media/08006",
                "/api/media/999999999999999999999999"), null);
        var ordered = inOrder(mapper);
        ordered.verify(mapper).deleteByTarget("POST", 1L);
        ordered.verify(mapper).insertIgnore(80060L, "POST", 1L);
        verifyNoMoreInteractions(mapper);
        service.syncPost(1L, List.of(), "/api/media/8006");
        verify(mapper).insertIgnore(8006L, "POST", 1L);
    }

    @Test
    void exactUrlsDifferFromContentAndClearEmptyValues() {
        var mapper = mock(MediaReferenceMapper.class);
        var service = new MediaReferenceService(mapper);
        service.syncArticle(2L, "/api/media/8006?x", "![图](/api/media/80060) /api/media/80060");
        verify(mapper).deleteByTarget("ARTICLE", 2L);
        verify(mapper).insertIgnore(80060L, "ARTICLE", 2L);
        service.syncUserAvatar(3L, "https://example.com/api/media/8006");
        service.syncPost(4L, null, "/api/media/8006?x");
        service.syncUserAvatar(5L, null);
        verify(mapper).deleteByTarget("USER", 3L);
        verify(mapper).deleteByTarget("POST", 4L);
        verify(mapper).deleteByTarget("USER", 5L);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void productReferencesIncludeCoverGalleryAndVideo() {
        var mapper = mock(MediaReferenceMapper.class);
        var service = new MediaReferenceService(mapper);
        service.syncProduct(7L, "/api/media/701", List.of("/api/media/702", "/api/media/702"), "/api/media/703");
        var ordered = inOrder(mapper);
        ordered.verify(mapper).deleteByTarget("PRODUCT", 7L);
        ordered.verify(mapper).insertIgnore(701L, "PRODUCT", 7L);
        ordered.verify(mapper).insertIgnore(702L, "PRODUCT", 7L);
        ordered.verify(mapper).insertIgnore(703L, "PRODUCT", 7L);
        verifyNoMoreInteractions(mapper);
    }
}
