package com.jiyu.common.persistence;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.Instant;
import lombok.Data;

/** 所有数据库表对象共享的基础字段。 */
@Data
public abstract class BaseDO {
  @TableId(type = IdType.AUTO)
  private Long id;

  @Version private Long version;

  @TableField(fill = FieldFill.INSERT)
  private Instant createdAt;

  @TableField(fill = FieldFill.INSERT_UPDATE)
  private Instant updatedAt;
}
