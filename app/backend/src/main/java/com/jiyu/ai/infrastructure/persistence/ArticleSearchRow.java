package com.jiyu.ai.infrastructure.persistence;

import lombok.Data;

/**
 * 文章召回的最小事实投影；正文仅用于服务端截取有限片段，不直接返回给客户端。
 */
@Data
public class ArticleSearchRow {
    private Long id;
    private String title;
    private String summary;
    private String content;
}
