package com.ithua.ai.repository;

import java.util.List;

/**
 * 会话历史索引仓库（沿用课程框架接口）
 *
 * @author wx
 */
public interface ChatHistoryRepository {

    /**
     * 保存会话记录
     *
     * @param type   业务类型，如：chat、polish、proposal、roadshow
     * @param chatId 会话ID
     */
    void save(String type, String chatId);

    /**
     * 获取会话ID列表
     *
     * @param type 业务类型
     * @return 会话ID列表
     */
    List<String> getChatIds(String type);
}
