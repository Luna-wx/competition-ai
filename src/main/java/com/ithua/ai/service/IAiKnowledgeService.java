package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.KnowledgeDTO;
import com.ithua.ai.entity.po.AiKnowledge;

import java.util.List;

/**
 * <p>
 * AI 知识库表 服务类：竞赛制度知识维护与轻量检索增强（RAG-lite）
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IAiKnowledgeService extends IService<AiKnowledge> {

    /** 查询全部知识（后台管理） */
    List<AiKnowledge> listAll(String keyword);

    /** 新增知识条目 */
    AiKnowledge create(KnowledgeDTO dto);

    /** 修改知识条目 */
    AiKnowledge update(Long id, KnowledgeDTO dto);

    /** 删除知识条目 */
    void delete(Long id);

    /**
     * 按问题检索相关知识条目（用于注入提示词，实现检索增强）
     *
     * @param question 用户问题
     * @param limit    最多返回条数
     */
    List<AiKnowledge> retrieveForQuestion(String question, int limit);
}
