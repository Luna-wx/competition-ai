package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.ScoreDTO;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.Expert;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ReviewAssign;
import com.ithua.ai.entity.po.ReviewScore;
import com.ithua.ai.entity.query.ScoreQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.ScoreVO;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.ExpertMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.ReviewAssignMapper;
import com.ithua.ai.mapper.ReviewScoreMapper;
import com.ithua.ai.service.IReviewScoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 评审评分单表 服务实现类
 * </p>
 * 五维评分权重（沿用原有评审评分办法）：
 * 项目创新性 25%、商业价值与可行性 20%、团队协作与执行力 15%、
 * 社会价值与带动就业 20%、现场表达与答辩 20%。
 * 加权总分 = Σ(维度得分 × 权重)，保留两位小数。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class ReviewScoreServiceImpl extends ServiceImpl<ReviewScoreMapper, ReviewScore> implements IReviewScoreService {

    private final ReviewAssignMapper reviewAssignMapper;
    private final RegistrationMapper registrationMapper;
    private final CompetitionMapper competitionMapper;
    private final ExpertMapper expertMapper;

    @Override
    public PageResult<ScoreVO> pageScores(ScoreQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        List<ReviewScore> all = lambdaQuery()
                .eq(query.getCompetitionId() != null, ReviewScore::getCompetitionId, query.getCompetitionId())
                .eq(query.getRegistrationId() != null, ReviewScore::getRegistrationId, query.getRegistrationId())
                .eq(query.getExpertId() != null, ReviewScore::getExpertId, query.getExpertId())
                .eq(query.getAssignId() != null, ReviewScore::getAssignId, query.getAssignId())
                .eq(notBlank(query.getStatus()), ReviewScore::getStatus, query.getStatus())
                .orderByDesc(ReviewScore::getId)
                .list();
        List<ScoreVO> vos = toVoList(all);
        if (notBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim().toLowerCase();
            vos = vos.stream().filter(v -> contains(v.getRegistrationCode(), kw)
                    || contains(v.getProjectName(), kw) || contains(v.getExpertName(), kw)).toList();
        }
        int from = (int) Math.min((current - 1) * size, vos.size());
        int to = (int) Math.min(from + size, vos.size());
        return PageResult.of(new ArrayList<>(vos.subList(from, to)), vos.size(), current, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScoreVO submitScore(ScoreDTO dto) {
        ReviewAssign assign = reviewAssignMapper.selectById(dto.getAssignId());
        if (assign == null) {
            throw new BusinessException("指派记录不存在");
        }
        if (BusinessConstants.ASSIGN_RETURNED.equals(assign.getStatus())) {
            throw new BusinessException("该指派已退回，不能提交评分");
        }
        // 五维加权计算总分
        BigDecimal total = dto.getInnovation().multiply(BigDecimal.valueOf(BusinessConstants.W_INNOVATION))
                .add(dto.getCommercial().multiply(BigDecimal.valueOf(BusinessConstants.W_COMMERCIAL)))
                .add(dto.getTeam().multiply(BigDecimal.valueOf(BusinessConstants.W_TEAM)))
                .add(dto.getSocial().multiply(BigDecimal.valueOf(BusinessConstants.W_SOCIAL)))
                .add(dto.getPresentation().multiply(BigDecimal.valueOf(BusinessConstants.W_PRESENTATION)))
                .setScale(2, RoundingMode.HALF_UP);
        LocalDateTime now = LocalDateTime.now();
        ReviewScore score = lambdaQuery().eq(ReviewScore::getAssignId, assign.getId()).one();
        if (score == null) {
            score = new ReviewScore()
                    .setCode("SC" + System.currentTimeMillis() + (int) (Math.random() * 90 + 10))
                    .setAssignId(assign.getId())
                    .setRegistrationId(assign.getRegistrationId())
                    .setCompetitionId(assign.getCompetitionId())
                    .setExpertId(assign.getExpertId())
                    .setStatus("已提交")
                    .setScoreTime(now);
            applyScore(score, dto, total);
            save(score);
        } else {
            // 已提交的评分允许修正（重新计算总分）
            applyScore(score, dto, total);
            updateById(score);
        }
        // 回写指派状态为已提交
        ReviewAssign update = new ReviewAssign().setId(assign.getId())
                .setStatus(BusinessConstants.ASSIGN_SUBMITTED)
                .setSubmitTime(now);
        if (assign.getAcceptTime() == null) {
            update.setAcceptTime(now);
        }
        reviewAssignMapper.updateById(update);
        return toVoList(List.of(score)).get(0);
    }

    private void applyScore(ReviewScore score, ScoreDTO dto, BigDecimal total) {
        score.setInnovation(dto.getInnovation())
                .setCommercial(dto.getCommercial())
                .setTeam(dto.getTeam())
                .setSocial(dto.getSocial())
                .setPresentation(dto.getPresentation())
                .setTotal(total)
                .setComment(dto.getComment())
                .setStatus("已提交")
                .setScoreTime(LocalDateTime.now());
    }

    @Override
    public ScoreVO getByAssign(Long assignId) {
        ReviewScore score = lambdaQuery().eq(ReviewScore::getAssignId, assignId).one();
        if (score == null) {
            throw new BusinessException("该指派尚未提交评分");
        }
        return toVoList(List.of(score)).get(0);
    }

    @Override
    public List<ScoreVO> listByRegistration(Long registrationId) {
        List<ReviewScore> list = lambdaQuery().eq(ReviewScore::getRegistrationId, registrationId)
                .orderByAsc(ReviewScore::getId).list();
        return toVoList(list);
    }

    private List<ScoreVO> toVoList(List<ReviewScore> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Registration> regMap = registrationMapper.selectBatchIds(
                        list.stream().map(ReviewScore::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
        Map<Long, Expert> expertMap = expertMapper.selectBatchIds(
                        list.stream().map(ReviewScore::getExpertId).distinct().toList())
                .stream().collect(Collectors.toMap(Expert::getId, Function.identity()));
        Map<Long, Competition> compMap = competitionMapper.selectBatchIds(
                        list.stream().map(ReviewScore::getCompetitionId).distinct().toList())
                .stream().collect(Collectors.toMap(Competition::getId, Function.identity()));
        List<ScoreVO> result = new ArrayList<>();
        for (ReviewScore score : list) {
            ScoreVO vo = new ScoreVO();
            BeanUtils.copyProperties(score, vo);
            Registration reg = regMap.get(score.getRegistrationId());
            if (reg != null) {
                vo.setRegistrationCode(reg.getCode());
                vo.setProjectName(reg.getProjectName());
                vo.setTrack(reg.getTrack());
                vo.setGroupName(reg.getGroupName());
            }
            Expert expert = expertMap.get(score.getExpertId());
            if (expert != null) {
                vo.setExpertName(expert.getName());
                vo.setExpertUnit(expert.getUnit());
            }
            Competition comp = compMap.get(score.getCompetitionId());
            vo.setCompetitionName(comp == null ? "" : comp.getName());
            result.add(vo);
        }
        return result;
    }

    private boolean contains(String source, String keyword) {
        return source != null && source.toLowerCase().contains(keyword);
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
