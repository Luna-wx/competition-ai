package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 对话记录查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiLogQuery extends PageQuery {

    /** 业务类型 */
    private String chatType;

    /** 账号 */
    private String username;
}
