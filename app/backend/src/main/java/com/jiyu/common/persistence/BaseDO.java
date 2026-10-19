package com.jiyu.common.persistence;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.Instant;
import lombok.Data;

/**
 * 所有数据库表对象共享的基础字段。
 *
 * <p>{@code version} 供乐观锁使用——商品更新、媒体软删等并发敏感写路径都依赖它做条件更新； 审计时间由 {@link AuditMetaObjectHandler}
 * 自动填充，业务代码不手动赋值。 不引入 delete 字段：软删由各表自己的 deleted_at 语义表达（并非所有表都需要软删）。
 */
@Data
public abstract class BaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;

    @Version
    private Long version;

    @TableField(fill = FieldFill.INSERT)
    private Instant createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Instant updatedAt;
}
