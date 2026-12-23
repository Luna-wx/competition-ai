package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.DupCheck;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.query.DupCheckQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.DupCheckMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.service.IDupCheckService;
import com.ithua.ai.util.TextSimilarityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 查重记录表 服务实现类
 * </p>
 * 查重算法（沿用原有系统）：以项目简介文本为比对对象，
 * 综合相似度 = 0.6 × 3-gram Jaccard 相似度 + 0.4 × 64 位 SimHash 汉明距离相似度；
 * 综合相似度 ≥ 0.85 判定“高度疑似重复”，≥ 0.70 标记“需人工复核”，其余为“未发现重复”。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class DupCheckServiceImpl extends ServiceImpl<DupCheckMapper, DupCheck> implements IDupCheckService {

    private final RegistrationMapper registrationMapper;
    private final CompetitionMapper competitionMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<DupCheck> scanCompetition(Long competitionId) {
        Competition competition = competitionMapper.selectById(competitionId);
        if (competition == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        // 同一竞赛内参与查重的有效项目（审查不通过的退出比对）
        List<Registration> regs = registrationMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Registration>()
                        .eq(Registration::getCompetitionId, competitionId)
                        .ne(Registration::getStatus, BusinessConstants.REG_REJECTED)
                        .orderByAsc(Registration::getId));
        // 清除该竞赛旧查重结果，重新全量比对
        lambdaUpdate().eq(DupCheck::getCompetitionId, competitionId).remove();
        LocalDateTime now = LocalDateTime.now();
        List<DupCheck> inserted = new ArrayList<>();
        for (Registration reg : regs) {
            if (reg.getIntro() == null || reg.getIntro().isBlank()) {
                continue;
            }
            Registration bestTarget = null;
            double[] best = null;
            for (Registration other : regs) {
                if (other.getId().equals(reg.getId()) || other.getIntro() == null || other.getIntro().isBlank()) {
                    continue;
                }
                double[] combined = TextSimilarityUtil.combined(reg.getIntro(), other.getIntro());
                if (best == null || combined[0] > best[0]) {
                    best = combined;
                    bestTarget = other;
                }
            }
            if (best == null || best[0] < BusinessConstants.DUP_MID) {
                continue;
            }
            DupCheck check = new DupCheck()
                    .setRegistrationId(reg.getId())
                    .setCompetitionId(competitionId)
                    .setProjectCode(reg.getCode())
                    .setProjectName(reg.getProjectName())
                    .setTargetRegistrationId(bestTarget.getId())
                    .setTargetCode(bestTarget.getCode())
                    .setTargetName(bestTarget.getProjectName())
                    .setJaccard(BigDecimal.valueOf(best[1]))
                    .setSimhash(BigDecimal.valueOf(best[2]))
                    .setSimilarity(BigDecimal.valueOf(best[0]))
                    .setConclusion(TextSimilarityUtil.verdict(best[0]))
                    .setScanTime(now);
            save(check);
            inserted.add(check);
        }
        return inserted;
    }

    @Override
    public DupCheck latestByRegistration(Long registrationId) {
        return lambdaQuery().eq(DupCheck::getRegistrationId, registrationId)
                .orderByDesc(DupCheck::getSimilarity).orderByDesc(DupCheck::getId)
                .last("LIMIT 1").one();
    }

    @Override
    public PageResult<DupCheck> pageChecks(DupCheckQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        Page<DupCheck> page = lambdaQuery()
                .eq(query.getCompetitionId() != null, DupCheck::getCompetitionId, query.getCompetitionId())
                .eq(query.getRegistrationId() != null, DupCheck::getRegistrationId, query.getRegistrationId())
                .eq(notBlank(query.getConclusion()), DupCheck::getConclusion, query.getConclusion())
                .and(notBlank(query.getKeyword()), w -> w.like(DupCheck::getProjectName, query.getKeyword())
                        .or().like(DupCheck::getProjectCode, query.getKeyword())
                        .or().like(DupCheck::getTargetName, query.getKeyword()))
                .orderByDesc(DupCheck::getSimilarity).orderByDesc(DupCheck::getId)
                .page(new Page<>(current, size));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public List<DupCheck> listByCompetition(Long competitionId) {
        // 每个项目仅取相似度最高的一条
        List<DupCheck> all = lambdaQuery().eq(DupCheck::getCompetitionId, competitionId)
                .orderByDesc(DupCheck::getSimilarity).list();
        Map<Long, DupCheck> best = new HashMap<>();
        for (DupCheck c : all) {
            best.putIfAbsent(c.getRegistrationId(), c);
        }
        return new ArrayList<>(best.values());
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
