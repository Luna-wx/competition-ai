package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.entity.po.AiChatLog;
import com.ithua.ai.entity.query.AiLogQuery;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.mapper.AiChatLogMapper;
import com.ithua.ai.service.IAiChatLogService;
import com.ithua.ai.util.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * AI 对话记录表 服务实现类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Slf4j
@Service
public class AiChatLogServiceImpl extends ServiceImpl<AiChatLogMapper, AiChatLog> implements IAiChatLogService {

    @Override
    public void log(String chatType, String question, String answer) {
        try {
            LoginUser user = UserContext.get();
            AiChatLog record = new AiChatLog()
                    .setUserId(user == null ? null : user.getUserId())
                    .setUsername(user == null ? "anonymous" : user.getUsername())
                    .setChatType(chatType)
                    .setQuestion(question == null ? "" : question)
                    .setAnswer(answer == null ? "" : answer)
                    .setCreateTime(LocalDateTime.now());
            save(record);
        } catch (Exception e) {
            log.warn("AI 对话记录保存失败：{}", e.getMessage());
        }
    }

    @Override
    public PageResult<AiChatLog> pageLogs(AiLogQuery query, boolean onlyMine) {
        LoginUser loginUser = UserContext.require();
        Long userId = onlyMine || !loginUser.isAdmin() ? loginUser.getUserId() : null;
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        Page<AiChatLog> page = lambdaQuery()
                .eq(userId != null, AiChatLog::getUserId, userId)
                .eq(query.getChatType() != null && !query.getChatType().isBlank(), AiChatLog::getChatType, query.getChatType())
                .like(query.getUsername() != null && !query.getUsername().isBlank(), AiChatLog::getUsername, query.getUsername())
                .and(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        w -> w.like(AiChatLog::getQuestion, query.getKeyword())
                                .or().like(AiChatLog::getAnswer, query.getKeyword()))
                .orderByDesc(AiChatLog::getId)
                .page(new Page<>(current, size));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
