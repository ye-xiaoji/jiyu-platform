package com.jiyu.media.web;

import com.jiyu.media.domain.MediaType;
import java.time.Instant;
import java.util.List;

/** 媒体接口 DTO。 */
public final class MediaDtos {
  private MediaDtos() {}

  public record View(
      Long id,
      String url,
      MediaType mediaType,
      String mimeType,
      Long sizeBytes,
      Integer width,
      Integer height,
      String originalName,
      Instant createdAt) {}

  public record AdminView(
      View media,
      Long ownerId,
      String ownerUsername,
      long referenceCount,
      boolean orphan,
      String association,
      List<ReferenceView> references) {}

  public record ReferenceView(String type, Long targetId, String title, String url) {}

  public record CleanupResult(long count) {}
}
