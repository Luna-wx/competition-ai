package com.ithua.ai.entity.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * AI 知识库表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("ai_knowledge")
public class AiKnowledge implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 知识标题 */
    private String title;

    /** 分类 */
    private String category;

    /** 关键词 */
    private String keywords;

    /** 知识内容 */
    private String content;

    /** 状态：1-启用，0-停用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

}
