package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.po.AiChatLog;
import com.ithua.ai.entity.query.AiLogQuery;
import com.ithua.ai.entity.vo.PageResult;

/**
 * <p>
 * AI 对话记录表 服务类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IAiChatLogService extends IService<AiChatLog> {

    /** 记录一次 AI 调用（业务类型：qa / polish / proposal / roadshow） */
    void log(String chatType, String question, String answer);

    /** 分页查询 AI 对话记录（学生仅看本人） */
    PageResult<AiChatLog> pageLogs(AiLogQuery query, boolean onlyMine);
}
