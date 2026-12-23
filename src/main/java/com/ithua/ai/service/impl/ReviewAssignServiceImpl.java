package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.AssignDTO;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.Expert;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ReviewAssign;
import com.ithua.ai.entity.po.ReviewScore;
import com.ithua.ai.entity.query.AssignmentQuery;
import com.ithua.ai.entity.vo.AssignmentVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.ExpertMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.ReviewAssignMapper;
import com.ithua.ai.mapper.ReviewScoreMapper;
import com.ithua.ai.service.IExpertService;
import com.ithua.ai.service.IReviewAssignService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 评审指派表 服务实现类
 * </p>
 * 指派规则（沿用原有系统）：
 * 1. 每个参赛项目默认指派 3 位评审专家，最多 5 位；
 * 2. 专家回避（同单位、本人为指导教师、回避中/停用）的项目不得指派；
 * 3. 自动指派时优先选择当前在评项目数少（工作量低）的可用专家；
 * 4. 指派状态：已指派 → 已接受 → 已提交（或已退回）。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class ReviewAssignServiceImpl extends ServiceImpl<ReviewAssignMapper, ReviewAssign>
        implements IReviewAssignService {

    private final RegistrationMapper registrationMapper;
    private final CompetitionMapper competitionMapper;
    private final ExpertMapper expertMapper;
    private final ReviewScoreMapper reviewScoreMapper;
    private final IExpertService expertService;

    @Override
    public PageResult<AssignmentVO> pageAssignments(AssignmentQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        List<ReviewAssign> all = lambdaQuery()
                .eq(query.getCompetitionId() != null, ReviewAssign::getCompetitionId, query.getCompetitionId())
                .eq(query.getRegistrationId() != null, ReviewAssign::getRegistrationId, query.getRegistrationId())
                .eq(query.getExpertId() != null, ReviewAssign::getExpertId, query.getExpertId())
                .eq(notBlank(query.getStatus()), ReviewAssign::getStatus, query.getStatus())
                .orderByDesc(ReviewAssign::getId)
                .list();
        List<AssignmentVO> vos = toVoList(all);
        // 关键词过滤：报名编号、项目名称、专家姓名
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
    public List<AssignmentVO> listByRegistration(Long registrationId) {
        List<ReviewAssign> list = lambdaQuery().eq(ReviewAssign::getRegistrationId, registrationId)
                .orderByAsc(ReviewAssign::getId).list();
        return toVoList(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<AssignmentVO> assignExperts(AssignDTO dto) {
        Registration reg = registrationMapper.selectById(dto.getRegistrationId());
        if (reg == null) {
            throw new BusinessException("参赛项目不存在");
        }
        if (!BusinessConstants.REG_PASSED.equals(reg.getStatus())
                && !BusinessConstants.REG_SCORED.equals(reg.getStatus())) {
            throw new BusinessException("仅形式审查通过的项目可以指派评审专家，当前状态：" + reg.getStatus());
        }
        Competition comp = competitionMapper.selectById(reg.getCompetitionId());
        if (comp == null) {
            throw new BusinessException("所属竞赛不存在");
        }
        if (!BusinessConstants.COMP_REVIEWING.equals(comp.getStatus())) {
            throw new BusinessException("竞赛当前状态为“" + comp.getStatus() + "”，需先流转为“评审中”才能指派专家");
        }
        // 已占用名额的指派（已退回的不占名额）
        List<ReviewAssign> active = lambdaQuery().eq(ReviewAssign::getRegistrationId, reg.getId())
                .ne(ReviewAssign::getStatus, BusinessConstants.ASSIGN_RETURNED).list();
        if (!active.isEmpty()) {
            throw new BusinessException("该项目已有 " + active.size() + " 位专家在评，如需调整请先删除或等待退回后再指派");
        }
        int count = dto.getCount() == null ? BusinessConstants.DEFAULT_EXPERTS_PER_PROJECT : dto.getCount();
        if (count < 1 || active.size() + count > BusinessConstants.MAX_EXPERTS_PER_PROJECT) {
            throw new BusinessException("单个项目最多指派 " + BusinessConstants.MAX_EXPERTS_PER_PROJECT + " 位专家");
        }
        // 候选专家：指定专家 或 全部可用专家
        List<Expert> chosen = new ArrayList<>();
        if (dto.getExpertIds() != null && !dto.getExpertIds().isEmpty()) {
            if (dto.getExpertIds().size() != count) {
                throw new BusinessException("指定专家人数（" + dto.getExpertIds().size() + "）与指派人数（" + count + "）不一致");
            }
            for (Long expertId : dto.getExpertIds()) {
                Expert expert = expertMapper.selectById(expertId);
                if (expert == null) {
                    throw new BusinessException("专家不存在（ID=" + expertId + "）");
                }
                if (!BusinessConstants.EXPERT_AVAILABLE.equals(expert.getStatus())) {
                    throw new BusinessException("专家「" + expert.getName() + "」当前状态为“" + expert.getStatus() + "”，不能指派");
                }
                String reason = expertService.avoidReason(expertId, reg.getId());
                if (reason != null) {
                    throw new BusinessException("专家「" + expert.getName() + "」需回避：" + reason);
                }
                chosen.add(expert);
            }
        } else {
            List<Expert> candidates = expertMapper.selectList(
                            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Expert>()
                                    .eq(Expert::getStatus, BusinessConstants.EXPERT_AVAILABLE))
                    .stream()
                    .filter(e -> expertService.avoidReason(e.getId(), reg.getId()) == null)
                    .sorted(Comparator.comparing((Expert e) -> e.getAssignCount() == null ? 0 : e.getAssignCount())
                            .thenComparing(Expert::getId))
                    .toList();
            if (candidates.size() < count) {
                throw new BusinessException("可用评审专家不足：需要 " + count + " 位，当前可指派 " + candidates.size() + " 位");
            }
            chosen.addAll(candidates.subList(0, count));
        }
        // 写入指派单并累计专家工作量
        LocalDateTime now = LocalDateTime.now();
        long base = System.currentTimeMillis();
        List<ReviewAssign> created = new ArrayList<>();
        int idx = 1;
        for (Expert expert : chosen) {
            ReviewAssign assign = new ReviewAssign()
                    .setCode("AS" + base + String.format("%02d", idx++))
                    .setRegistrationId(reg.getId())
                    .setCompetitionId(reg.getCompetitionId())
                    .setExpertId(expert.getId())
                    .setStatus(BusinessConstants.ASSIGN_ASSIGNED)
                    .setMatchScore(matchScore(expert, reg))
                    .setAssignTime(now);
            save(assign);
            expertMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Expert>()
                    .eq(Expert::getId, expert.getId())
                    .setSql("assign_count = IFNULL(assign_count, 0) + 1"));
            created.add(assign);
        }
        return toVoList(created);
    }

    @Override
    public AssignmentVO accept(Long id) {
        ReviewAssign assign = requireAssign(id);
        if (!BusinessConstants.ASSIGN_ASSIGNED.equals(assign.getStatus())) {
            throw new BusinessException("仅“已指派”状态可以接受，当前状态：" + assign.getStatus());
        }
        assign.setStatus(BusinessConstants.ASSIGN_ACCEPTED).setAcceptTime(LocalDateTime.now());
        updateById(assign);
        return toVoList(List.of(assign)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssignmentVO returnAssign(Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("请填写退回原因");
        }
        ReviewAssign assign = requireAssign(id);
        if (!BusinessConstants.ASSIGN_ASSIGNED.equals(assign.getStatus())
                && !BusinessConstants.ASSIGN_ACCEPTED.equals(assign.getStatus())) {
            throw new BusinessException("仅“已指派”或“已接受”状态可以退回，当前状态：" + assign.getStatus());
        }
        assign.setStatus(BusinessConstants.ASSIGN_RETURNED).setAvoidReason("退回原因：" + reason.trim());
        updateById(assign);
        expertMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Expert>()
                .eq(Expert::getId, assign.getExpertId())
                .setSql("assign_count = GREATEST(IFNULL(assign_count, 0) - 1, 0)"));
        return toVoList(List.of(assign)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAssignment(Long id) {
        ReviewAssign assign = requireAssign(id);
        if (BusinessConstants.ASSIGN_SUBMITTED.equals(assign.getStatus())) {
            throw new BusinessException("专家已提交评分，不能删除指派记录");
        }
        removeById(id);
        expertMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Expert>()
                .eq(Expert::getId, assign.getExpertId())
                .setSql("assign_count = GREATEST(IFNULL(assign_count, 0) - 1, 0)"));
    }

    private ReviewAssign requireAssign(Long id) {
        ReviewAssign assign = getById(id);
        if (assign == null) {
            throw new BusinessException("指派记录不存在");
        }
        return assign;
    }

    /** 领域匹配度：专家专业领域关键词命中项目信息的数量，60 分起步，每命中 1 个 +10 分，最高 95 分 */
    private int matchScore(Expert expert, Registration reg) {
        String text = String.join(" ", nvl(reg.getTrack()), nvl(reg.getGroupName()),
                nvl(reg.getProjectName()), nvl(reg.getIntro()), nvl(reg.getStage()));
        int hits = 0;
        if (expert.getField() != null) {
            for (String kw : expert.getField().split("[、,，;；/\\s]+")) {
                if (!kw.isBlank() && text.contains(kw.trim())) {
                    hits++;
                }
            }
        }
        return Math.min(95, 60 + hits * 10);
    }

    private List<AssignmentVO> toVoList(List<ReviewAssign> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Registration> regMap = registrationMapper.selectBatchIds(
                        list.stream().map(ReviewAssign::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
        Map<Long, Expert> expertMap = expertMapper.selectBatchIds(
                        list.stream().map(ReviewAssign::getExpertId).distinct().toList())
                .stream().collect(Collectors.toMap(Expert::getId, Function.identity()));
        Set<Long> compIds = regMap.values().stream().map(Registration::getCompetitionId).collect(Collectors.toSet());
        Map<Long, Competition> compMap = compIds.isEmpty() ? Map.of()
                : competitionMapper.selectBatchIds(compIds).stream()
                .collect(Collectors.toMap(Competition::getId, Function.identity()));
        Set<Long> scoredAssignIds = new HashSet<>();
        for (ReviewScore score : reviewScoreMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReviewScore>()
                        .in(ReviewScore::getAssignId, list.stream().map(ReviewAssign::getId).toList()))) {
            scoredAssignIds.add(score.getAssignId());
        }
        List<AssignmentVO> result = new ArrayList<>();
        for (ReviewAssign a : list) {
            AssignmentVO vo = new AssignmentVO();
            BeanUtils.copyProperties(a, vo);
            Registration reg = regMap.get(a.getRegistrationId());
            if (reg != null) {
                vo.setRegistrationCode(reg.getCode());
                vo.setProjectName(reg.getProjectName());
                vo.setTrack(reg.getTrack());
                vo.setGroupName(reg.getGroupName());
                Competition comp = compMap.get(reg.getCompetitionId());
                vo.setCompetitionName(comp == null ? "" : comp.getName());
            }
            Expert expert = expertMap.get(a.getExpertId());
            if (expert != null) {
                vo.setExpertName(expert.getName());
                vo.setExpertUnit(expert.getUnit());
                vo.setExpertTitle(expert.getTitle());
                vo.setExpertField(expert.getField());
            }
            vo.setScored(scoredAssignIds.contains(a.getId()));
            result.add(vo);
        }
        return result;
    }

    private boolean contains(String source, String keyword) {
        return source != null && source.toLowerCase().contains(keyword);
    }

    private String nvl(String text) {
        return text == null ? "" : text;
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
