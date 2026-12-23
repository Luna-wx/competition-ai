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
 * AI 对话记录表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("ai_chat_log")
public class AiChatLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 账号 */
    private String username;

    /** 业务类型：qa/polish/proposal/roadshow */
    private String chatType;

    /** 用户输入 */
    private String question;

    /** AI回复 */
    private String answer;

    /** 时间 */
    private LocalDateTime createTime;

}
