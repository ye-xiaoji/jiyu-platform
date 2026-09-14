package com.jiyu.ai.infrastructure.persistence;

import lombok.Data;

/** 文章召回的最小事实投影，不携带文章正文。 */
@Data
public class ArticleSearchRow {
  private Long id;
  private String title;
  private String summary;
}
