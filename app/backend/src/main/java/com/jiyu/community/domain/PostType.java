package com.jiyu.community.domain;

/**
 * 动态类型及其展示语义。
 */
public enum PostType {
    DEVLOG("日常开发"),
    PROJECT("项目进展"),
    TECH_DEMO("技术展示"),
    HELP("技术求助");

    private final String text;

    PostType(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}
