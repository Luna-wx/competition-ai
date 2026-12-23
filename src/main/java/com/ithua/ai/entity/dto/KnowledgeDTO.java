package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 知识库维护参数
 *
 * @author wx
 */
@Data
public class KnowledgeDTO {

    /** 知识标题 */
    @NotBlank(message = "知识标题不能为空")
    private String title;

    /** 分类 */
    private String category;

    /** 关键词（逗号分隔） */
    private String keywords;

    /** 知识内容 */
    @NotBlank(message = "知识内容不能为空")
    private String content;

    /** 状态：1-启用，0-停用 */
    private Integer status;
}
