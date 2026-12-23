package com.ithua.ai.service.impl;

import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.po.Achievement;
import com.ithua.ai.entity.po.AiChatLog;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.DupCheck;
import com.ithua.ai.entity.po.Expert;
import com.ithua.ai.entity.po.FormReview;
import com.ithua.ai.entity.po.Material;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ReviewAssign;
import com.ithua.ai.entity.po.ReviewScore;
import com.ithua.ai.entity.po.ScoreAppeal;
import com.ithua.ai.entity.po.ScoreResult;
import com.ithua.ai.entity.po.TransformTrack;
import com.ithua.ai.entity.po.User;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.RegistrationVO;
import com.ithua.ai.entity.query.RegistrationQuery;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.service.IAchievementService;
import com.ithua.ai.service.IAiChatLogService;
import com.ithua.ai.service.ICompetitionService;
import com.ithua.ai.service.IDupCheckService;
import com.ithua.ai.service.IExpertService;
import com.ithua.ai.service.IFormReviewService;
import com.ithua.ai.service.IMaterialService;
import com.ithua.ai.service.IRegistrationService;
import com.ithua.ai.service.IReviewAssignService;
import com.ithua.ai.service.IReviewScoreService;
import com.ithua.ai.service.IScoreAppealService;
import com.ithua.ai.service.IScoreResultService;
import com.ithua.ai.service.IStatisticsService;
import com.ithua.ai.service.ITransformTrackService;
import com.ithua.ai.service.IUserService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 统计分析与报表服务实现
 * <p>
 * 指标口径说明：
 * - 材料齐全：项目同时提交商业计划书（BP）、参赛 PPT（PPT）、佐证材料（PROOF）；
 * - 评审进度：已提交评分单数 / 全部有效指派数；
 * - 转化落地金额：转化阶段为“已签约”或“已落地”的合同金额合计（万元）。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements IStatisticsService {

    private final ICompetitionService competitionService;
    private final IRegistrationService registrationService;
    private final IMaterialService materialService;
    private final IFormReviewService formReviewService;
    private final IDupCheckService dupCheckService;
    private final IExpertService expertService;
    private final IReviewAssignService reviewAssignService;
    private final IReviewScoreService reviewScoreService;
    private final IScoreResultService scoreResultService;
    private final IScoreAppealService scoreAppealService;
    private final IAchievementService achievementService;
    private final ITransformTrackService transformTrackService;
    private final IUserService userService;
    private final IAiChatLogService aiChatLogService;

    @Override
    public Map<String, Object> overview() {
        LocalDateTime now = LocalDateTime.now();
        List<Competition> competitions = competitionService.lambdaQuery().list();
        List<Registration> regs = registrationService.lambdaQuery().list();
        List<Material> materials = materialService.lambdaQuery().list();
        List<ScoreResult> results = scoreResultService.lambdaQuery().list();
        List<TransformTrack> tracks = transformTrackService.lambdaQuery().list();
        List<User> students = userService.lambdaQuery().eq(User::getRole, BusinessConstants.ROLE_STUDENT).list();
        Map<String, Integer> compStatus = countBy(competitions.stream().map(Competition::getStatus).toList(),
                BusinessConstants.COMPETITION_STATUS_LIST);
        Map<String, Integer> regStatus = countBy(regs.stream().map(Registration::getStatus).toList(),
                BusinessConstants.REGISTRATION_STATUS_LIST);
        Map<String, Integer> awardStats = countBy(results.stream().map(ScoreResult::getAwardLevel).filter(java.util.Objects::nonNull).toList(),
                BusinessConstants.AWARD_LEVELS);
        // 待办事项
        long pendingReview = regs.stream().filter(r -> BusinessConstants.REG_PENDING.equals(r.getStatus())
                || BusinessConstants.REG_RETURNED.equals(r.getStatus())).count();
        long pendingAppeal = scoreAppealService.lambdaQuery().eq(ScoreAppeal::getStatus, BusinessConstants.APPEAL_PENDING).count();
        long pendingAssign = regs.stream().filter(r -> BusinessConstants.REG_PASSED.equals(r.getStatus())).count();
        long needRecheck = results.stream().filter(r -> "需复核".equals(r.getConsistency())).count();
        // 即将截止的报名中竞赛
        List<Map<String, Object>> upcoming = competitions.stream()
                .filter(c -> BusinessConstants.COMP_SIGNUP.equals(c.getStatus()))
                .filter(c -> c.getSignupEnd() == null || c.getSignupEnd().isAfter(now))
                .sorted(Comparator.comparing(Competition::getSignupEnd, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(5)
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", c.getId());
                    m.put("name", c.getName());
                    m.put("status", c.getStatus());
                    m.put("signupEnd", c.getSignupEnd() == null ? "" : c.getSignupEnd().toString());
                    m.put("quota", c.getQuota());
                    m.put("registeredCount", c.getRegisteredCount());
                    m.put("quotaLeft", Math.max(c.getQuota() - (c.getRegisteredCount() == null ? 0 : c.getRegisteredCount()), 0));
                    return m;
                }).toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("competitionCount", competitions.size());
        data.put("signupCompetitionCount", compStatus.getOrDefault(BusinessConstants.COMP_SIGNUP, 0));
        data.put("registrationCount", regs.size());
        data.put("materialCount", materials.size());
        data.put("studentCount", students.size());
        data.put("expertCount", expertService.count());
        data.put("achievementCount", achievementService.count());
        data.put("transformCount", tracks.size());
        data.put("resultCount", results.size());
        data.put("aiCallCount", aiChatLogService.count());
        data.put("pendingReview", pendingReview);
        data.put("pendingAssign", pendingAssign);
        data.put("pendingAppeal", pendingAppeal);
        data.put("needRecheck", needRecheck);
        data.put("competitionStatus", toChart(compStatus));
        data.put("registrationStatus", toChart(regStatus));
        data.put("awardStatus", toChart(awardStats));
        data.put("signAmount", sumSignedAmount(tracks));
        data.put("upcoming", upcoming);
        return data;
    }

    @Override
    public Map<String, Object> studentOverview() {
        LoginUser user = UserContext.require();
        LocalDateTime now = LocalDateTime.now();
        List<Registration> myRegs = registrationService.lambdaQuery().eq(Registration::getUserId, user.getUserId()).list();
        List<Long> myRegIds = myRegs.stream().map(Registration::getId).toList();
        List<Material> myMaterials = myRegIds.isEmpty() ? List.of()
                : materialService.lambdaQuery().in(Material::getRegistrationId, myRegIds).list();
        List<ScoreResult> myResults = myRegIds.isEmpty() ? List.of()
                : scoreResultService.lambdaQuery().in(ScoreResult::getRegistrationId, myRegIds).list();
        long awards = myResults.stream().filter(r -> !BusinessConstants.GRADE_NONE.equals(r.getAwardLevel())).count();
        // 可报名的竞赛（报名中、未报名、未截止）
        List<Map<String, Object>> openCompetitions = competitionService.lambdaQuery()
                .eq(Competition::getStatus, BusinessConstants.COMP_SIGNUP)
                .list().stream()
                .filter(c -> competitionService.isSignupOpen(c))
                .filter(c -> myRegs.stream().noneMatch(r -> r.getCompetitionId().equals(c.getId())))
                .sorted(Comparator.comparing(Competition::getSignupEnd, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(5)
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", c.getId());
                    m.put("name", c.getName());
                    m.put("type", c.getType());
                    m.put("signupEnd", c.getSignupEnd() == null ? "" : c.getSignupEnd().toString());
                    m.put("quotaLeft", Math.max(c.getQuota() - (c.getRegisteredCount() == null ? 0 : c.getRegisteredCount()), 0));
                    return m;
                }).toList();
        // 最近报名记录
        RegistrationQuery rq = new RegistrationQuery();
        rq.setCurrent(1L);
        rq.setSize(5L);
        List<RegistrationVO> recent = registrationService.pageRegistrations(rq, true).getRecords();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("myRegistrationCount", myRegs.size());
        data.put("myMaterialCount", myMaterials.size());
        data.put("myAwardCount", awards);
        data.put("myResultCount", myResults.size());
        data.put("myReturnedCount", myRegs.stream().filter(r -> BusinessConstants.REG_RETURNED.equals(r.getStatus())).count());
        data.put("openCompetitions", openCompetitions);
        data.put("recentRegistrations", recent);
        data.put("now", now.toString());
        return data;
    }

    @Override
    public Map<String, Object> competitionReport(Long competitionId) {
        Competition comp = competitionService.getById(competitionId);
        if (comp == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        List<Registration> regs = registrationService.lambdaQuery()
                .eq(Registration::getCompetitionId, competitionId).list();
        List<Long> regIds = regs.stream().map(Registration::getId).toList();
        List<Material> materials = regIds.isEmpty() ? List.of()
                : materialService.lambdaQuery().in(Material::getRegistrationId, regIds).list();
        List<FormReview> reviews = formReviewService.lambdaQuery().eq(FormReview::getCompetitionId, competitionId).list();
        List<DupCheck> dups = dupCheckService.lambdaQuery().eq(DupCheck::getCompetitionId, competitionId).list();
        List<ReviewAssign> assigns = reviewAssignService.lambdaQuery().eq(ReviewAssign::getCompetitionId, competitionId).list();
        List<ReviewScore> scores = reviewScoreService.lambdaQuery().eq(ReviewScore::getCompetitionId, competitionId).list();
        List<ScoreResult> results = scoreResultService.lambdaQuery().eq(ScoreResult::getCompetitionId, competitionId).list();

        // —— 报名结构 ——
        Map<String, Integer> byCollege = groupCount(regs, Registration::getCollege);
        Map<String, Integer> byTrack = groupCount(regs, Registration::getTrack);
        Map<String, Integer> byGroup = groupCount(regs, Registration::getGroupName);
        Map<String, Integer> byStage = groupCount(regs, Registration::getStage);
        Map<String, Integer> byStatus = countBy(regs.stream().map(Registration::getStatus).toList(), BusinessConstants.REGISTRATION_STATUS_LIST);

        // —— 材料齐全度 ——
        Map<Long, java.util.Set<String>> typesByReg = materials.stream().collect(Collectors.groupingBy(
                Material::getRegistrationId, Collectors.mapping(Material::getMaterialType, Collectors.toSet())));
        long complete = regs.stream().filter(r -> {
            java.util.Set<String> types = typesByReg.getOrDefault(r.getId(), java.util.Set.of());
            return types.containsAll(BusinessConstants.MATERIAL_TYPES);
        }).count();
        Map<String, Integer> materialByType = countBy(materials.stream().map(Material::getMaterialType).toList(),
                BusinessConstants.MATERIAL_TYPES);

        // —— 重点审查与查重 ——
        Map<String, Integer> reviewByConclusion = countBy(reviews.stream().map(FormReview::getConclusion).toList(),
                List.of(BusinessConstants.REVIEW_PASS, BusinessConstants.REVIEW_RETURN, BusinessConstants.REVIEW_REJECT));
        Map<String, Integer> dupByConclusion = countBy(dups.stream().map(DupCheck::getConclusion).toList(),
                List.of(BusinessConstants.DUP_HIGH_TEXT, BusinessConstants.DUP_MID_TEXT, BusinessConstants.DUP_NONE_TEXT));

        // —— 评审进度 ——
        long assignTotal = assigns.stream().filter(a -> !BusinessConstants.ASSIGN_RETURNED.equals(a.getStatus())).count();
        long assignSubmitted = assigns.stream().filter(a -> BusinessConstants.ASSIGN_SUBMITTED.equals(a.getStatus())).count();
        long assignPending = assigns.stream().filter(a -> BusinessConstants.ASSIGN_ASSIGNED.equals(a.getStatus())
                || BusinessConstants.ASSIGN_ACCEPTED.equals(a.getStatus())).count();
        long assignReturned = assigns.stream().filter(a -> BusinessConstants.ASSIGN_RETURNED.equals(a.getStatus())).count();
        Map<String, Integer> scoreByStatus = countBy(scores.stream().map(ReviewScore::getStatus).toList(), List.of("已提交", "草稿"));

        // —— 获奖结构与分数统计 ——
        Map<String, Integer> awardStats = countBy(results.stream().map(ScoreResult::getAwardLevel).filter(java.util.Objects::nonNull).toList(),
                BusinessConstants.AWARD_LEVELS);
        BigDecimal avg = BigDecimal.ZERO;
        BigDecimal max = BigDecimal.ZERO;
        BigDecimal min = BigDecimal.ZERO;
        if (!results.isEmpty()) {
            BigDecimal sum = results.stream().map(ScoreResult::getFinalScore).filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long cnt = results.stream().filter(r -> r.getFinalScore() != null).count();
            if (cnt > 0) {
                avg = sum.divide(BigDecimal.valueOf(cnt), 2, RoundingMode.HALF_UP);
                max = results.stream().map(ScoreResult::getFinalScore).filter(java.util.Objects::nonNull)
                        .max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
                min = results.stream().map(ScoreResult::getFinalScore).filter(java.util.Objects::nonNull)
                        .min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
            }
        }
        long needRecheck = results.stream().filter(r -> "需复核".equals(r.getConsistency())).count();

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("competitionId", comp.getId());
        report.put("competitionName", comp.getName());
        report.put("competitionStatus", comp.getStatus());
        report.put("quota", comp.getQuota());
        report.put("registeredCount", comp.getRegisteredCount());
        report.put("registrationCount", regs.size());
        report.put("materialCount", materials.size());
        report.put("completeCount", complete);
        report.put("completeRate", regs.isEmpty() ? 0 : BigDecimal.valueOf(complete * 100.0 / regs.size()).setScale(1, RoundingMode.HALF_UP));
        report.put("byCollege", toChart(byCollege));
        report.put("byTrack", toChart(byTrack));
        report.put("byGroup", toChart(byGroup));
        report.put("byStage", toChart(byStage));
        report.put("byStatus", toChart(byStatus));
        report.put("materialByType", toChart(materialByType));
        report.put("reviewByConclusion", toChart(reviewByConclusion));
        report.put("dupByConclusion", toChart(dupByConclusion));
        report.put("assignTotal", assignTotal);
        report.put("assignSubmitted", assignSubmitted);
        report.put("assignPending", assignPending);
        report.put("assignReturned", assignReturned);
        report.put("scoreSubmitCount", assignSubmitted);
        report.put("scoreByStatus", toChart(scoreByStatus));
        report.put("resultCount", results.size());
        report.put("awardStats", toChart(awardStats));
        report.put("avgScore", avg);
        report.put("maxScore", max);
        report.put("minScore", min);
        report.put("needRecheck", needRecheck);
        return report;
    }

    @Override
    public List<Map<String, Object>> competitionSummaries() {
        List<Competition> list = competitionService.lambdaQuery().orderByDesc(Competition::getId).list();
        return list.stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("code", c.getCode());
            m.put("name", c.getName());
            m.put("type", c.getType());
            m.put("level", c.getLevel());
            m.put("status", c.getStatus());
            m.put("quota", c.getQuota());
            m.put("registeredCount", c.getRegisteredCount());
            m.put("signupEnd", c.getSignupEnd() == null ? "" : c.getSignupEnd().toString());
            return m;
        }).toList();
    }

    @Override
    public Map<String, Object> achievementReport() {
        List<Achievement> achievements = achievementService.lambdaQuery().list();
        List<TransformTrack> tracks = transformTrackService.lambdaQuery().list();
        Map<String, Integer> byType = countBy(achievements.stream().map(Achievement::getType).toList(), BusinessConstants.ACHIEVEMENT_TYPES);
        Map<String, Integer> byStatus = countBy(achievements.stream().map(Achievement::getStatus).toList(),
                List.of(BusinessConstants.ACHIEVEMENT_REGISTERED, BusinessConstants.ACHIEVEMENT_VERIFIED, BusinessConstants.ACHIEVEMENT_VOID));
        Map<String, Integer> transformByStage = countBy(tracks.stream().map(TransformTrack::getStage).toList(), BusinessConstants.TRANSFORM_STAGES);
        Map<String, Integer> transformByMode = countBy(tracks.stream().map(TransformTrack::getMode).toList(), BusinessConstants.TRANSFORM_MODES);
        long convertible = achievements.stream().filter(a -> a.getConvertible() != null && a.getConvertible() == 1).count();
        BigDecimal signedAmount = sumSignedAmount(tracks);
        BigDecimal totalAmount = tracks.stream().map(TransformTrack::getAmount)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        long landed = tracks.stream().filter(t -> BusinessConstants.TRANSFORM_LANDED.equals(t.getStage())).count();
        long signed = tracks.stream().filter(t -> BusinessConstants.TRANSFORM_SIGNED.equals(t.getStage())).count();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("achievementCount", achievements.size());
        data.put("convertibleCount", convertible);
        data.put("byType", toChart(byType));
        data.put("byStatus", toChart(byStatus));
        data.put("transformCount", tracks.size());
        data.put("transformByStage", toChart(transformByStage));
        data.put("transformByMode", toChart(transformByMode));
        data.put("totalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
        data.put("signedAmount", signedAmount);
        data.put("signedCount", signed);
        data.put("landedCount", landed);
        data.put("expertWorkload", expertService.workload());
        return data;
    }

    /* ---------------- 统计辅助方法 ---------------- */

    private Map<String, Integer> countBy(List<String> values, List<String> dict) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String key : dict) {
            map.put(key, 0);
        }
        for (String v : values) {
            if (v == null) {
                continue;
            }
            map.merge(v, 1, Integer::sum);
        }
        return map;
    }

    private <T> Map<String, Integer> groupCount(List<T> list, java.util.function.Function<T, String> getter) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (T item : list) {
            String key = getter.apply(item);
            if (key == null || key.isBlank()) {
                key = "未填写";
            }
            map.merge(key, 1, Integer::sum);
        }
        return map.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    private List<Map<String, Object>> toChart(Map<String, Integer> map) {
        List<Map<String, Object>> list = new ArrayList<>();
        map.forEach((k, v) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", k);
            item.put("value", v);
            list.add(item);
        });
        return list;
    }

    private BigDecimal sumSignedAmount(List<TransformTrack> tracks) {
        return tracks.stream()
                .filter(t -> BusinessConstants.TRANSFORM_SIGNED.equals(t.getStage())
                        || BusinessConstants.TRANSFORM_LANDED.equals(t.getStage()))
                .map(TransformTrack::getAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
