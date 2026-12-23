package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.ReviewDTO;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.DupCheck;
import com.ithua.ai.entity.po.FormReview;
import com.ithua.ai.entity.po.Material;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.TeamMember;
import com.ithua.ai.entity.query.FormReviewQuery;
import com.ithua.ai.entity.vo.FormReviewVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.FormReviewMapper;
import com.ithua.ai.mapper.MaterialMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.service.IDupCheckService;
import com.ithua.ai.service.IFormReviewService;
import com.ithua.ai.service.IMaterialService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 材料形式审查单表 服务实现类
 * </p>
 * 自动形式审查规则：
 * 1. 必备材料：商业计划书（BP）、参赛 PPT（PPT）、佐证材料（PROOF）齐全；
 * 2. 材料格式：历史或异常扩展名不符合要求计入不合格项；
 * 3. 项目规范：项目名称 ≥ 4 字、简介 ≥ 80 字、团队 3—15 人、团队成员与人数一致、指导教师 ≤ 3 人；
 * 4. 查重结论：高度疑似重复（≥ 0.85）必须整改；需人工复核（0.70—0.85）提示管理员复核；
 * 5. 结论：无缺交、无不合格且无高度疑似重复 → 通过；否则退回补正（累计不超过 3 次，超过则不通过）。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class FormReviewServiceImpl extends ServiceImpl<FormReviewMapper, FormReview> implements IFormReviewService {

    private static final String ADVISOR_SPLIT = "[、,，;；/\\s]+";

    private final RegistrationMapper registrationMapper;
    private final CompetitionMapper competitionMapper;
    private final MaterialMapper materialMapper;
    private final IDupCheckService dupCheckService;
    private final IMaterialService materialService;
    private final com.ithua.ai.mapper.TeamMemberMapper teamMemberMapper;

    @Override
    public PageResult<FormReviewVO> pageReviews(FormReviewQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        Page<FormReview> page = lambdaQuery()
                .eq(query.getCompetitionId() != null, FormReview::getCompetitionId, query.getCompetitionId())
                .eq(query.getRegistrationId() != null, FormReview::getRegistrationId, query.getRegistrationId())
                .eq(notBlank(query.getConclusion()), FormReview::getConclusion, query.getConclusion())
                .orderByDesc(FormReview::getId)
                .page(new Page<>(current, size));
        return PageResult.of(toVoList(page.getRecords()), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> scanCompetition(Long competitionId) {
        Competition competition = competitionMapper.selectById(competitionId);
        if (competition == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        // 1. 先对该竞赛全部项目做一次全量查重
        dupCheckService.scanCompetition(competitionId);
        // 2. 对尚未通过审查的项目逐项执行形式审查
        List<Registration> regs = registrationMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Registration>()
                        .eq(Registration::getCompetitionId, competitionId)
                        .in(Registration::getStatus, List.of(BusinessConstants.REG_PENDING, BusinessConstants.REG_RETURNED))
                        .orderByAsc(Registration::getId));
        List<FormReviewVO> reviews = new ArrayList<>();
        int passed = 0;
        int returned = 0;
        int rejected = 0;
        for (Registration reg : regs) {
            FormReview review = reviewOne(reg, competition, UserContext.userId(), null, "自动审查");
            reviews.add(toVoList(List.of(review)).get(0));
            if (BusinessConstants.REVIEW_PASS.equals(review.getConclusion())) {
                passed++;
            } else if (BusinessConstants.REVIEW_RETURN.equals(review.getConclusion())) {
                returned++;
            } else {
                rejected++;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("competitionName", competition.getName());
        result.put("scanned", regs.size());
        result.put("passed", passed);
        result.put("returned", returned);
        result.put("rejected", rejected);
        result.put("reviews", reviews);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormReviewVO scanOne(Long registrationId) {
        Registration reg = registrationMapper.selectById(registrationId);
        if (reg == null) {
            throw new BusinessException("报名记录不存在");
        }
        if (!BusinessConstants.REG_PENDING.equals(reg.getStatus())
                && !BusinessConstants.REG_RETURNED.equals(reg.getStatus())) {
            throw new BusinessException("当前项目状态为“" + reg.getStatus() + "”，无需重复形式审查");
        }
        Competition competition = competitionMapper.selectById(reg.getCompetitionId());
        FormReview review = reviewOne(reg, competition, UserContext.userId(), null, "自动审查");
        return toVoList(List.of(review)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormReviewVO manualReview(ReviewDTO dto) {
        Registration reg = registrationMapper.selectById(dto.getRegistrationId());
        if (reg == null) {
            throw new BusinessException("报名记录不存在");
        }
        if (!BusinessConstants.REG_PENDING.equals(reg.getStatus())
                && !BusinessConstants.REG_RETURNED.equals(reg.getStatus())) {
            throw new BusinessException("当前项目状态为“" + reg.getStatus() + "”，不能人工下达审查结论");
        }
        String conclusion = dto.getConclusion();
        if (!BusinessConstants.REVIEW_PASS.equals(conclusion)
                && !BusinessConstants.REVIEW_RETURN.equals(conclusion)
                && !BusinessConstants.REVIEW_REJECT.equals(conclusion)) {
            throw new BusinessException("审查结论只能为：通过 / 退回补正 / 不通过");
        }
        int returnCount = reg.getReturnCount() == null ? 0 : reg.getReturnCount();
        if (BusinessConstants.REVIEW_RETURN.equals(conclusion) && returnCount >= BusinessConstants.MAX_RETURN_COUNT) {
            throw new BusinessException("该项目退回补正次数已达上限（" + BusinessConstants.MAX_RETURN_COUNT + " 次），只能给出“不通过”结论");
        }
        String opinion = dto.getOpinion() == null || dto.getOpinion().isBlank()
                ? "管理员人工审查：" + conclusion : dto.getOpinion().trim();
        Competition competition = competitionMapper.selectById(reg.getCompetitionId());
        FormReview review = reviewOne(reg, competition, UserContext.userId(), conclusion, opinion);
        return toVoList(List.of(review)).get(0);
    }

    @Override
    public List<FormReviewVO> listByRegistration(Long registrationId) {
        List<FormReview> list = lambdaQuery().eq(FormReview::getRegistrationId, registrationId)
                .orderByDesc(FormReview::getId).list();
        return toVoList(list);
    }

    /**
     * 对单个报名项目执行形式审查并落库
     *
     * @param forcedConclusion 人工指定结论；为空时按规则自动判定
     * @param forcedOpinion    人工审查意见；为空时按规则生成
     */
    private FormReview reviewOne(Registration reg, Competition comp, Long reviewerId,
                                 String forcedConclusion, String forcedOpinion) {
        List<Material> materials = materialMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Material>()
                        .eq(Material::getRegistrationId, reg.getId()));
        Map<String, Material> byType = materials.stream()
                .collect(Collectors.toMap(Material::getMaterialType, m -> m, (a, b) -> a));
        List<String> tips = new ArrayList<>();
        int missingCount = 0;
        // 1. 必备材料齐全性检查
        for (String type : BusinessConstants.MATERIAL_TYPES) {
            if (!byType.containsKey(type)) {
                missingCount++;
                tips.add("缺交" + BusinessConstants.MATERIAL_TYPE_NAMES.get(type));
            }
        }
        // 2. 材料格式检查（历史数据或异常扩展名）
        int invalidMaterialCount = 0;
        for (Material m : materials) {
            if (!extAllowed(m.getMaterialType(), m.getFileExt())) {
                invalidMaterialCount++;
                tips.add(BusinessConstants.MATERIAL_TYPE_NAMES.getOrDefault(m.getMaterialType(), m.getMaterialType())
                        + "格式不符合要求（." + m.getFileExt() + "）");
            }
        }
        // 3. 项目规范检查
        int ruleIssues = 0;
        String projectName = reg.getProjectName() == null ? "" : reg.getProjectName().trim();
        if (projectName.length() < BusinessConstants.MIN_NAME_LEN) {
            ruleIssues++;
            tips.add("项目名称不足 " + BusinessConstants.MIN_NAME_LEN + " 个字");
        }
        String intro = reg.getIntro() == null ? "" : reg.getIntro().trim();
        if (intro.length() < BusinessConstants.MIN_INTRO_LEN) {
            ruleIssues++;
            tips.add("项目简介不足 " + BusinessConstants.MIN_INTRO_LEN + " 字（当前 " + intro.length() + " 字）");
        }
        int teamSize = reg.getTeamSize() == null ? 0 : reg.getTeamSize();
        if (teamSize < BusinessConstants.MIN_TEAM_SIZE || teamSize > BusinessConstants.MAX_TEAM_SIZE) {
            ruleIssues++;
            tips.add("团队人数需为 " + BusinessConstants.MIN_TEAM_SIZE + "—" + BusinessConstants.MAX_TEAM_SIZE + " 人");
        }
        long memberCount = countMembers(reg.getId());
        if (memberCount != teamSize) {
            ruleIssues++;
            tips.add("团队成员记录数（" + memberCount + "）与团队人数（" + teamSize + "）不一致");
        }
        if (reg.getAdvisor() != null && !reg.getAdvisor().isBlank()) {
            long advisorCount = java.util.Arrays.stream(reg.getAdvisor().trim().split(ADVISOR_SPLIT))
                    .filter(a -> !a.isBlank()).count();
            if (advisorCount > BusinessConstants.MAX_TEACHERS) {
                ruleIssues++;
                tips.add("指导教师超过 " + BusinessConstants.MAX_TEACHERS + " 人");
            }
        }
        if (reg.getStage() != null && !reg.getStage().isBlank()
                && !BusinessConstants.PROJECT_STAGES.contains(reg.getStage())) {
            ruleIssues++;
            tips.add("项目阶段不合法");
        }
        int invalidCount = invalidMaterialCount + ruleIssues;

        // 4. 查重结论
        DupCheck dup = dupCheckService.latestByRegistration(reg.getId());
        BigDecimal dupSimilarity = dup == null ? null : dup.getSimilarity();
        String dupConclusion = dup == null ? BusinessConstants.DUP_NONE_TEXT : dup.getConclusion();
        boolean dupHigh = dup != null && dupSimilarity != null
                && dupSimilarity.doubleValue() >= BusinessConstants.DUP_HIGH;
        if (dupHigh) {
            tips.add("查重高度疑似重复（与「" + dup.getTargetName() + "」综合相似度 " + dupSimilarity + "），请修改项目简介后重新提交");
        } else if (dup != null && BusinessConstants.DUP_MID_TEXT.equals(dupConclusion)) {
            tips.add("查重需人工复核（与「" + dup.getTargetName() + "」综合相似度 " + dupSimilarity + "）");
        }

        // 5. 判定结论
        int returnCount = reg.getReturnCount() == null ? 0 : reg.getReturnCount();
        String conclusion;
        if (forcedConclusion != null) {
            conclusion = forcedConclusion;
        } else if (missingCount == 0 && invalidCount == 0 && !dupHigh) {
            conclusion = BusinessConstants.REVIEW_PASS;
        } else if (returnCount >= BusinessConstants.MAX_RETURN_COUNT) {
            conclusion = BusinessConstants.REVIEW_REJECT;
        } else {
            conclusion = BusinessConstants.REVIEW_RETURN;
        }
        String opinion = forcedOpinion;
        if (opinion == null) {
            if (BusinessConstants.REVIEW_PASS.equals(conclusion)) {
                opinion = tips.isEmpty() ? "材料齐全、格式规范，形式审查通过" : String.join("；", tips);
            } else {
                opinion = String.join("；", tips);
            }
        }
        if (opinion.length() > 300) {
            opinion = opinion.substring(0, 297) + "...";
        }

        // 6. 回写报名状态与退回次数
        LocalDateTime now = LocalDateTime.now();
        String regStatus;
        String materialStatus;
        String materialComment;
        if (BusinessConstants.REVIEW_PASS.equals(conclusion)) {
            regStatus = BusinessConstants.REG_PASSED;
            materialStatus = BusinessConstants.MATERIAL_REVIEWED;
            materialComment = "形式审查通过";
        } else if (BusinessConstants.REVIEW_RETURN.equals(conclusion)) {
            regStatus = BusinessConstants.REG_RETURNED;
            materialStatus = BusinessConstants.MATERIAL_NEED_FIX;
            materialComment = opinion;
            returnCount = returnCount + 1;
        } else {
            regStatus = BusinessConstants.REG_REJECTED;
            materialStatus = BusinessConstants.MATERIAL_REVIEWED;
            materialComment = "形式审查不通过";
        }
        registrationMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Registration>()
                .eq(Registration::getId, reg.getId())
                .set(Registration::getStatus, regStatus)
                .set(Registration::getReturnCount, returnCount)
                .set(Registration::getUpdateTime, now));
        materialService.markReviewStatus(reg.getId(), materialStatus, materialComment);

        // 7. 写入审查单
        FormReview review = new FormReview()
                .setReviewNo("FR" + System.currentTimeMillis() + (int) (Math.random() * 90 + 10))
                .setRegistrationId(reg.getId())
                .setCompetitionId(reg.getCompetitionId())
                .setReviewerId(reviewerId)
                .setConclusion(conclusion)
                .setMissingCount(missingCount)
                .setInvalidCount(invalidCount)
                .setReturnCount(returnCount)
                .setDupSimilarity(dupSimilarity)
                .setDupTargetName(dup == null ? null : dup.getTargetName())
                .setDupConclusion(dupConclusion)
                .setRuleTips(tips.isEmpty() ? "未发现规则问题" : String.join("；", tips))
                .setOpinion(opinion)
                .setReviewTime(now);
        save(review);
        return review;
    }

    /** 统计团队成员数（直接查询成员表，避免与报名服务循环依赖） */
    private long countMembers(Long registrationId) {
        return teamMemberMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getRegistrationId, registrationId));
    }

    private boolean extAllowed(String materialType, String ext) {
        if (materialType == null || ext == null) {
            return false;
        }
        return switch (materialType) {
            case BusinessConstants.MAT_BP -> BusinessConstants.BP_EXTENSIONS.contains(ext.toLowerCase());
            case BusinessConstants.MAT_PPT -> BusinessConstants.PPT_EXTENSIONS.contains(ext.toLowerCase());
            case BusinessConstants.MAT_PROOF -> BusinessConstants.PROOF_EXTENSIONS.contains(ext.toLowerCase());
            default -> false;
        };
    }

    private List<FormReviewVO> toVoList(List<FormReview> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Registration> regMap = registrationMapper.selectBatchIds(
                        list.stream().map(FormReview::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
        Map<Long, Competition> compMap = competitionMapper.selectBatchIds(
                        list.stream().map(FormReview::getCompetitionId).filter(java.util.Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(Competition::getId, Function.identity()));
        List<FormReviewVO> result = new ArrayList<>();
        for (FormReview fr : list) {
            FormReviewVO vo = new FormReviewVO();
            BeanUtils.copyProperties(fr, vo);
            Registration reg = regMap.get(fr.getRegistrationId());
            Competition comp = compMap.get(fr.getCompetitionId());
            if (reg != null) {
                vo.setRegistrationCode(reg.getCode());
                vo.setProjectName(reg.getProjectName());
                vo.setTrack(reg.getTrack());
                vo.setGroupName(reg.getGroupName());
                vo.setCollege(reg.getCollege());
                vo.setLeaderName(reg.getLeaderName());
            }
            vo.setCompetitionName(comp == null ? "" : comp.getName());
            result.add(vo);
        }
        return result;
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
