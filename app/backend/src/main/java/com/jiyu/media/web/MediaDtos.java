package com.jiyu.media.web;

import com.jiyu.media.domain.MediaType;
import java.time.Instant;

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
      View media, Long ownerId, long referenceCount, boolean orphan, String association) {}

  public record CleanupResult(long count) {}
}
