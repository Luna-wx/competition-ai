package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.entity.dto.KnowledgeDTO;
import com.ithua.ai.entity.po.AiKnowledge;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.AiKnowledgeMapper;
import com.ithua.ai.service.IAiKnowledgeService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * <p>
 * AI 知识库表 服务实现类
 * </p>
 * 轻量检索增强：将启用状态的知识条目按“关键词命中 + 标题命中 + 内容字符重叠”打分排序，
 * 取前 N 条注入大模型提示词，降低模型编造制度规则的风险。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
public class AiKnowledgeServiceImpl extends ServiceImpl<AiKnowledgeMapper, AiKnowledge> implements IAiKnowledgeService {

    @Override
    public List<AiKnowledge> listAll(String keyword) {
        return lambdaQuery()
                .and(keyword != null && !keyword.isBlank(),
                        w -> w.like(AiKnowledge::getTitle, keyword)
                                .or().like(AiKnowledge::getCategory, keyword)
                                .or().like(AiKnowledge::getKeywords, keyword)
                                .or().like(AiKnowledge::getContent, keyword))
                .orderByAsc(AiKnowledge::getId).list();
    }

    @Override
    public AiKnowledge create(KnowledgeDTO dto) {
        AiKnowledge k = new AiKnowledge()
                .setTitle(dto.getTitle().trim())
                .setCategory(dto.getCategory())
                .setKeywords(dto.getKeywords())
                .setContent(dto.getContent().trim())
                .setStatus(dto.getStatus() == null ? 1 : dto.getStatus())
                .setCreateTime(LocalDateTime.now());
        save(k);
        return k;
    }

    @Override
    public AiKnowledge update(Long id, KnowledgeDTO dto) {
        AiKnowledge k = getById(id);
        if (k == null) {
            throw new BusinessException("知识条目不存在");
        }
        k.setTitle(dto.getTitle().trim())
                .setCategory(dto.getCategory())
                .setKeywords(dto.getKeywords())
                .setContent(dto.getContent().trim())
                .setStatus(dto.getStatus() == null ? k.getStatus() : dto.getStatus());
        updateById(k);
        return k;
    }

    @Override
    public void delete(Long id) {
        AiKnowledge k = getById(id);
        if (k == null) {
            throw new BusinessException("知识条目不存在");
        }
        removeById(id);
    }

    @Override
    public List<AiKnowledge> retrieveForQuestion(String question, int limit) {
        if (question == null || question.isBlank()) {
            return List.of();
        }
        String q = question.toLowerCase();
        List<AiKnowledge> enabled = lambdaQuery().eq(AiKnowledge::getStatus, 1).list();
        List<Scored> scored = new ArrayList<>();
        for (AiKnowledge k : enabled) {
            int score = 0;
            // 1. 关键词精确命中权重最高
            if (k.getKeywords() != null) {
                for (String kw : k.getKeywords().split("[,，、;；\\s]+")) {
                    if (!kw.isBlank() && q.contains(kw.trim().toLowerCase())) {
                        score += 5;
                    }
                }
            }
            // 2. 标题 / 分类中出现问题中的连续两字词
            String title = (k.getTitle() == null ? "" : k.getTitle()) + (k.getCategory() == null ? "" : k.getCategory());
            score += ngramOverlap(q, title.toLowerCase());
            // 3. 内容字符重叠（低权重）
            String content = k.getContent() == null ? "" : k.getContent().toLowerCase();
            for (int i = 0; i + 2 <= q.length(); i++) {
                String gram = q.substring(i, i + 2);
                if (content.contains(gram)) {
                    score++;
                }
            }
            if (score > 0) {
                scored.add(new Scored(k, score));
            }
        }
        return scored.stream()
                .sorted(Comparator.comparingInt((Scored s) -> s.score).reversed()
                        .thenComparing(s -> s.knowledge.getId()))
                .limit(Math.max(limit, 1))
                .map(s -> s.knowledge)
                .toList();
    }

    private int ngramOverlap(String q, String target) {
        int hits = 0;
        for (int i = 0; i + 2 <= q.length(); i++) {
            if (target.contains(q.substring(i, i + 2))) {
                hits += 2;
            }
        }
        return hits;
    }

    private record Scored(AiKnowledge knowledge, int score) {
    }
}
