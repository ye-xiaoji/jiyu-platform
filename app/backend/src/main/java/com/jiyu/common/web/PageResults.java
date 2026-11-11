package com.jiyu.common.web;

import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.function.Function;

/** 只转换当前页记录，原样保留查询得到的分页元数据。 */
public final class PageResults {
    private PageResults() {}

    public static <T, R> PageResult<R> of(IPage<T> page, Function<T, R> mapper) {
        return new PageResult<>(page.getRecords().stream().map(mapper).toList(),
                page.getCurrent(), page.getSize(), page.getTotal());
    }
}
