package com.jiyu.media.projection;

/** 关系表计数独立于目标展示，悬挂引用也保守阻止 GC。 */
public record MediaReferenceCountRow(Long mediaId, long referenceCount) {}
