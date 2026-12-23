package com.ithua.ai.service;

import com.ithua.ai.entity.dto.PolishDTO;
import com.ithua.ai.entity.dto.ProposalDTO;
import com.ithua.ai.entity.dto.QaDTO;
import com.ithua.ai.entity.dto.RoadshowDTO;
import com.ithua.ai.entity.vo.AiAnswerVO;
import com.ithua.ai.entity.vo.MessageVO;

import java.util.List;

/**
 * Spring AI 智能服务：竞赛智能问答、竞赛通知润色、申报书辅助建议、路演提示词辅助
 * <p>
 * 所有大模型能力统一封装在 Spring AI 的 ChatClient 内，业务层不直接发起任何 HTTP 调用。
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IAiService {

    /** 竞赛智能问答（知识库检索增强 + 会话记忆 + Function Calling） */
    AiAnswerVO qa(QaDTO dto);

    /** 竞赛通知智能润色 */
    AiAnswerVO polish(PolishDTO dto);

    /** 申报书辅助建议 */
    AiAnswerVO proposal(ProposalDTO dto);

    /** 路演提示词辅助 */
    AiAnswerVO roadshow(RoadshowDTO dto);

    /** 查询某个会话的记忆消息（用于前端恢复多轮对话） */
    List<MessageVO> memory(String chatId);

    /** 查询某业务类型的全部会话ID（会话历史索引，沿用课程框架仓库） */
    List<String> chatIds(String type);
}
