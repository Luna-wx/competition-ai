package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.KnowledgeDTO;
import com.ithua.ai.entity.dto.PolishDTO;
import com.ithua.ai.entity.dto.ProposalDTO;
import com.ithua.ai.entity.dto.QaDTO;
import com.ithua.ai.entity.dto.RoadshowDTO;
import com.ithua.ai.entity.po.AiChatLog;
import com.ithua.ai.entity.po.AiKnowledge;
import com.ithua.ai.entity.query.AiLogQuery;
import com.ithua.ai.entity.vo.AiAnswerVO;
import com.ithua.ai.entity.vo.MessageVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IAiChatLogService;
import com.ithua.ai.service.IAiKnowledgeService;
import com.ithua.ai.service.IAiService;
import com.ithua.ai.service.IOperationLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Spring AI 智能模块接口
 * <p>
 * 四大能力：竞赛智能问答（/ai/qa）、竞赛通知润色（/ai/polish）、
 * 申报书辅助建议（/ai/proposal）、路演提示词辅助（/ai/roadshow）；
 * 另提供会话记忆查询、AI 调用记录与知识库维护。
 *
 * @author wx
 */
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiController {

    private final IAiService aiService;
    private final IAiChatLogService aiChatLogService;
    private final IAiKnowledgeService aiKnowledgeService;
    private final IOperationLogService operationLogService;

    /** 竞赛智能问答（知识库检索 + 会话记忆 + 业务工具调用） */
    @PostMapping("/qa")
    public Result<AiAnswerVO> qa(@Valid @RequestBody QaDTO dto) {
        return Result.success(aiService.qa(dto));
    }

    /** 竞赛通知智能润色 */
    @PostMapping("/polish")
    public Result<AiAnswerVO> polish(@Valid @RequestBody PolishDTO dto) {
        AiAnswerVO vo = aiService.polish(dto);
        operationLogService.record("AI 通知润色", "润色通知草稿 " + dto.getContent().length() + " 字"
                + (vo.getFallback() ? "（本地降级模板）" : "（大模型生成）"));
        return Result.success(vo);
    }

    /** 申报书辅助建议 */
    @PostMapping("/proposal")
    public Result<AiAnswerVO> proposal(@Valid @RequestBody ProposalDTO dto) {
        AiAnswerVO vo = aiService.proposal(dto);
        operationLogService.record("AI 申报书建议", "项目「" + dto.getProjectName() + "」生成申报书建议"
                + (vo.getFallback() ? "（本地降级模板）" : "（大模型生成）"));
        return Result.success(vo);
    }

    /** 路演提示词辅助 */
    @PostMapping("/roadshow")
    public Result<AiAnswerVO> roadshow(@Valid @RequestBody RoadshowDTO dto) {
        AiAnswerVO vo = aiService.roadshow(dto);
        operationLogService.record("AI 路演提示词", "项目「" + dto.getProjectName() + "」生成路演提示词"
                + (vo.getFallback() ? "（本地降级模板）" : "（大模型生成）"));
        return Result.success(vo);
    }

    /** 查询某个问答会话的短期记忆消息 */
    @GetMapping("/memory")
    public Result<List<MessageVO>> memory(@RequestParam String chatId) {
        return Result.success(aiService.memory(chatId));
    }

    /** 查询会话历史索引 */
    @GetMapping("/chat-ids")
    public Result<List<String>> chatIds(@RequestParam(required = false, defaultValue = "qa") String type) {
        return Result.success(aiService.chatIds(type));
    }

    /** 分页查询 AI 调用记录（管理员） */
    @GetMapping("/logs")
    @RequireRole
    public Result<PageResult<AiChatLog>> logs(AiLogQuery query) {
        return Result.success(aiChatLogService.pageLogs(query, false));
    }

    /** 查询知识库条目（登录用户） */
    @GetMapping("/knowledge")
    public Result<List<AiKnowledge>> knowledgeList(@RequestParam(required = false) String keyword) {
        return Result.success(aiKnowledgeService.listAll(keyword));
    }

    /** 新增知识条目（管理员） */
    @PostMapping("/knowledge")
    @RequireRole
    public Result<AiKnowledge> knowledgeCreate(@Valid @RequestBody KnowledgeDTO dto) {
        AiKnowledge k = aiKnowledgeService.create(dto);
        operationLogService.record("新增知识库条目", "新增知识「" + k.getTitle() + "」");
        return Result.success("知识条目已新增", k);
    }

    /** 修改知识条目（管理员） */
    @PutMapping("/knowledge/{id}")
    @RequireRole
    public Result<AiKnowledge> knowledgeUpdate(@PathVariable Long id, @Valid @RequestBody KnowledgeDTO dto) {
        AiKnowledge k = aiKnowledgeService.update(id, dto);
        operationLogService.record("修改知识库条目", "修改知识「" + k.getTitle() + "」");
        return Result.success("知识条目已更新", k);
    }

    /** 删除知识条目（管理员） */
    @DeleteMapping("/knowledge/{id}")
    @RequireRole
    public Result<Void> knowledgeDelete(@PathVariable Long id) {
        aiKnowledgeService.delete(id);
        operationLogService.record("删除知识库条目", "删除知识 ID=" + id);
        return Result.success("知识条目已删除", null);
    }
}
