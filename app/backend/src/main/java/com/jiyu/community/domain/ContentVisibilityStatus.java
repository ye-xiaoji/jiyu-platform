package com.jiyu.community.domain;

/**
 * 社区内容可见状态；管理员隐藏可恢复，物理删除仍由独立删除操作负责。
 */
public enum ContentVisibilityStatus {
    VISIBLE,
    HIDDEN
}
