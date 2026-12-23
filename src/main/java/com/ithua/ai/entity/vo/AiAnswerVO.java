package com.ithua.ai.entity.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * AI 生成结果
 *
 * @author wx
 */
@Data
public class AiAnswerVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 业务类型：qa / polish / proposal / roadshow */
    private String type;

    /** 生成内容（Markdown 文本） */
    private String content;

    /** 是否由本地降级模板生成（大模型不可用时为 true） */
    private Boolean fallback;

    /** 提示信息 */
    private String tip;
}
