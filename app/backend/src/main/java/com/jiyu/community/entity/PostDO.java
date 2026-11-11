package com.jiyu.community.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.community.enums.HelpStatus;
import com.jiyu.community.enums.PostType;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动态持久化对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "post", autoResultMap = true)
public class PostDO extends BaseDO {
    private Long userId;
    private PostType type;
    private HelpStatus helpStatus;
    private String text;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode images;
    private String videoUrl;
    private ContentVisibilityStatus visibilityStatus;
    private Integer likeCount;
    private Integer favoriteCount;
}
