package com.jiyu.ai.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.regex.Pattern;

/**
 * AI 检索使用的文本口径：查询关键词切分与文章正文命中节选。
 *
 * <p>进程内引擎（Java）与内部工具接口共用同一实现，避免两条链路召回口径漂移。
 */
public final class AiSearchTerms {
    private static final Pattern SEGMENT_SEPARATOR = Pattern.compile("[\\p{Punct}\\p{IsPunctuation}\\s]+");
    private static final int MAX_KEYWORDS = 32;
    private static final int EXCERPT_RADIUS = 150;
    private static final int EXCERPT_LIMIT = 300;

    private AiSearchTerms() {
    }

    /**
     * 按标点与空白切段后取二字片段，最多 32 个；顺序按首次出现，供固定 SQL 的 ILIKE 打分使用。
     */
    public static List<String> keywords(String content) {
        if (content == null || content.isBlank())
            return List.of();
        LinkedHashMap<String, Boolean> keywords = new LinkedHashMap<>();
        for (String segment : SEGMENT_SEPARATOR.split(content)) {
            if (segment.length() < 2)
                continue;
            for (int index = 0; index < segment.length() - 1 && keywords.size() < MAX_KEYWORDS; index++) {
                keywords.putIfAbsent(segment.substring(index, index + 2), Boolean.TRUE);
            }
            if (keywords.size() >= MAX_KEYWORDS)
                break;
        }
        return List.copyOf(keywords.keySet());
    }

    /**
     * 取最早命中位置前后各约 150 字的正文节选（总长 ≤ 300 字）；正文无命中时退化为前 300 字，空正文返回"未提供"。
     *
     * <p>空白先归一化，避免把大段换行注入提示词。
     */
    public static String excerpt(String content, List<String> keywords) {
        String normalized = content == null ? "" : content.replaceAll("\\s+", " ").trim();
        if (normalized.isBlank())
            return "未提供";
        int hit = -1;
        for (String keyword : keywords) {
            if (keyword == null)
                continue;
            int index = normalized.indexOf(keyword);
            if (index >= 0 && (hit < 0 || index < hit))
                hit = index;
        }
        if (hit < 0)
            return shorten(normalized, EXCERPT_LIMIT);
        int start = Math.max(0, hit - EXCERPT_RADIUS);
        int end = Math.min(normalized.length(), start + EXCERPT_LIMIT);
        if (end - start < EXCERPT_LIMIT)
            start = Math.max(0, end - EXCERPT_LIMIT);
        return normalized.substring(start, end);
    }

    private static String shorten(String value, int limit) {
        return value.length() <= limit ? value : value.substring(0, limit);
    }
}
