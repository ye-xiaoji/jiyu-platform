package com.jiyu.common.web;

import static org.junit.jupiter.api.Assertions.*;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageResultsTest {
    @Test
    void mapsRecordsInOrderAndPreservesPagination() {
        Page<Integer> page = new Page<>(3, 7, 25);
        page.setRecords(List.of(9, 2));
        var result = PageResults.of(page, value -> "item-" + value);
        assertEquals(List.of("item-9", "item-2"), result.items());
        assertEquals(3, result.page());
        assertEquals(7, result.size());
        assertEquals(25, result.total());
    }

    @Test
    void emptyPageKeepsRequestedPositionAndTotal() {
        Page<Integer> page = new Page<>(9, 7, 25);
        var result = PageResults.of(page, value -> { throw new AssertionError("空页不调用映射"); });
        assertTrue(result.items().isEmpty());
        assertEquals(9, result.page());
        assertEquals(7, result.size());
        assertEquals(25, result.total());
    }
}
