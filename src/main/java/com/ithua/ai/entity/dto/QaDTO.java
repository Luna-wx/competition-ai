package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 竞赛智能问答参数
 *
 * @author wx
 */
@Data
public class QaDTO {

    /** 提问内容 */
    @NotBlank(message = "请输入你的问题") @Size(max = 1000, message = "问题不能超过 1000 字")
    private String question;

    /** 会话ID（多轮对话时传入） */
    private String chatId;
}
