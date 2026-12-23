package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ReviewScore;
import com.ithua.ai.entity.po.ScoreResult;
import com.ithua.ai.entity.query.ResultQuery;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.ResultVO;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.ReviewScoreMapper;
import com.ithua.ai.mapper.ScoreResultMapper;
import com.ithua.ai.service.IScoreResultService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 成绩合成与排名表 服务实现类
 * </p>
 * 成绩合成算法（沿用原有评审系统）：
 * 1. 单个项目至少 3 位专家提交有效评分才能合成；不足 5 位时取全部评分算术平均；
 * 2. 满 5 位专家时去掉一个最高分、一个最低分后取平均（去极值）；
 * 3. 组内最高分与最低分分差超过 20 分，一致性标记为“需复核”；
 * 4. 按“赛道 + 组别”分组按最终得分降序排名，同分时分差小者优先；
 * 5. 获奖等级：组内排名前 10% 一等奖、随后 20% 二等奖、随后 30% 三等奖，其余未获奖。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class ScoreResultServiceImpl extends ServiceImpl<ScoreResultMapper, ScoreResult> implements IScoreResultService {

    private final RegistrationMapper registrationMapper;
    private final ReviewScoreMapper reviewScoreMapper;
    private final CompetitionMapper competitionMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> calcCompetition(Long competitionId) {
        Competition comp = competitionMapper.selectById(competitionId);
        if (comp == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        if (BusinessConstants.COMP_FINISHED.equals(comp.getStatus())) {
            throw new BusinessException("竞赛已结束，成绩已归档，不能重新合成");
        }
        if (BusinessConstants.COMP_PREPARING.equals(comp.getStatus())
                || BusinessConstants.COMP_SIGNUP.equals(comp.getStatus())
                || BusinessConstants.COMP_FULL.equals(comp.getStatus())) {
            throw new BusinessException("竞赛当前状态为“" + comp.getStatus() + "”，需进入“评审中”后才能合成成绩");
        }
        // 参与合成的项目：形式审查通过及其后续状态
        List<Registration> regs = registrationMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Registration>()
                        .eq(Registration::getCompetitionId, competitionId)
                        .in(Registration::getStatus, List.of(BusinessConstants.REG_PASSED, BusinessConstants.REG_SCORED,
                                BusinessConstants.REG_AWARDED, BusinessConstants.REG_UNAWARDED))
                        .orderByAsc(Registration::getId));
        if (regs.isEmpty()) {
            throw new BusinessException("该竞赛没有形式审查通过的项目，无法合成成绩");
        }
        List<Long> regIds = regs.stream().map(Registration::getId).toList();
        Map<Long, List<ReviewScore>> scoreMap = reviewScoreMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReviewScore>()
                                .in(ReviewScore::getRegistrationId, regIds)
                                .eq(ReviewScore::getStatus, "已提交"))
                .stream().collect(Collectors.groupingBy(ReviewScore::getRegistrationId));

        LocalDateTime now = LocalDateTime.now();
        // 逐项目计算最终得分
        List<CalcItem> items = new ArrayList<>();
        List<Map<String, Object>> skipped = new ArrayList<>();
        for (Registration reg : regs) {
            List<ReviewScore> scores = scoreMap.getOrDefault(reg.getId(), List.of()).stream()
                    .filter(s -> s.getTotal() != null)
                    .toList();
            if (scores.size() < BusinessConstants.MIN_EXPERTS_FOR_RESULT) {
                Map<String, Object> skip = new LinkedHashMap<>();
                skip.put("registrationId", reg.getId());
                skip.put("code", reg.getCode());
                skip.put("projectName", reg.getProjectName());
                skip.put("reason", "已提交评分专家 " + scores.size() + " 位，不足 " + BusinessConstants.MIN_EXPERTS_FOR_RESULT + " 位");
                skipped.add(skip);
                continue;
            }
            List<BigDecimal> totals = scores.stream().map(ReviewScore::getTotal)
                    .sorted(Comparator.naturalOrder()).toList();
            BigDecimal min = totals.get(0);
            BigDecimal max = totals.get(totals.size() - 1);
            BigDecimal diff = max.subtract(min);
            boolean removeExtreme = scores.size() >= BusinessConstants.MIN_EXPERTS_FOR_TRIM;
            BigDecimal finalScore;
            if (removeExtreme) {
                // 去掉一个最高分和一个最低分后取平均
                List<BigDecimal> rest = totals.subList(1, totals.size() - 1);
                BigDecimal sum = rest.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                finalScore = sum.divide(BigDecimal.valueOf(rest.size()), 2, RoundingMode.HALF_UP);
            } else {
                BigDecimal sum = totals.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                finalScore = sum.divide(BigDecimal.valueOf(totals.size()), 2, RoundingMode.HALF_UP);
            }
            String consistency = diff.doubleValue() > BusinessConstants.CONSISTENCY_THRESHOLD ? "需复核" : "一致";
            String groupKey = nvl(reg.getTrack()) + " · " + nvl(reg.getGroupName());
            items.add(new CalcItem(reg, scores.size(), min, max, diff, removeExtreme, finalScore, consistency, groupKey));
        }
        if (items.isEmpty()) {
            throw new BusinessException("所有项目均未达到 " + BusinessConstants.MIN_EXPERTS_FOR_RESULT + " 位专家提交评分的要求，无法合成成绩");
        }

        // 按“赛道 + 组别”分组排名并评定获奖等级
        Map<String, List<CalcItem>> groups = items.stream()
                .collect(Collectors.groupingBy(i -> i.groupKey, LinkedHashMap::new, Collectors.toList()));
        for (Map.Entry<String, List<CalcItem>> entry : groups.entrySet()) {
            List<CalcItem> list = entry.getValue();
            list.sort(Comparator.comparing((CalcItem i) -> i.finalScore).reversed()
                    .thenComparing(i -> i.diff)
                    .thenComparing(i -> i.reg.getId()));
            int n = list.size();
            int q1 = Math.max(1, (int) Math.round(n * 0.10));
            int q2 = Math.max(1, (int) Math.round(n * 0.20));
            int q3 = Math.max(1, (int) Math.round(n * 0.30));
            for (int idx = 0; idx < n; idx++) {
                CalcItem item = list.get(idx);
                item.rankNo = idx + 1;
                item.groupTotal = n;
                int rank = idx + 1;
                if (rank <= q1) {
                    item.awardLevel = BusinessConstants.GRADE_FIRST;
                } else if (rank <= q1 + q2) {
                    item.awardLevel = BusinessConstants.GRADE_SECOND;
                } else if (rank <= q1 + q2 + q3) {
                    item.awardLevel = BusinessConstants.GRADE_THIRD;
                } else {
                    item.awardLevel = BusinessConstants.GRADE_NONE;
                }
            }
        }

        // 覆盖式写入成绩表，并回写报名状态与获奖信息
        lambdaUpdate().eq(ScoreResult::getCompetitionId, competitionId).remove();
        Map<String, Integer> awardCounts = new LinkedHashMap<>();
        for (String grade : BusinessConstants.AWARD_LEVELS) {
            awardCounts.put(grade, 0);
        }
        for (CalcItem item : items) {
            ScoreResult result = new ScoreResult()
                    .setRegistrationId(item.reg.getId())
                    .setCompetitionId(competitionId)
                    .setTrack(item.reg.getTrack())
                    .setGroupName(item.reg.getGroupName())
                    .setGroupKey(item.groupKey)
                    .setExpertCount(item.expertCount)
                    .setMinScore(item.min)
                    .setMaxScore(item.max)
                    .setDiff(item.diff)
                    .setRemoveExtreme(item.removeExtreme ? 1 : 0)
                    .setFinalScore(item.finalScore)
                    .setRankNo(item.rankNo)
                    .setGroupTotal(item.groupTotal)
                    .setAwardLevel(item.awardLevel)
                    .setConsistency(item.consistency)
                    .setCalcTime(now);
            save(result);
            item.saved = result;
            boolean awarded = !BusinessConstants.GRADE_NONE.equals(item.awardLevel);
            registrationMapper.update(null,
                    new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Registration>()
                            .eq(Registration::getId, item.reg.getId())
                            .set(Registration::getFinalScore, item.finalScore)
                            .set(Registration::getRankNo, item.rankNo)
                            .set(Registration::getAwardLevel, item.awardLevel)
                            .set(Registration::getStatus, awarded ? BusinessConstants.REG_AWARDED : BusinessConstants.REG_UNAWARDED)
                            .set(Registration::getUpdateTime, now));
            awardCounts.merge(item.awardLevel, 1, Integer::sum);
        }

        // 成绩合成后竞赛自动进入“已公示”阶段
        String newStatus = BusinessConstants.COMP_REVIEWING.equals(comp.getStatus())
                ? BusinessConstants.COMP_PUBLICITY : comp.getStatus();
        competitionMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Competition>()
                .eq(Competition::getId, competitionId)
                .set(Competition::getStatus, newStatus)
                .set(Competition::getUpdateTime, now));
        comp.setStatus(newStatus);

        List<ScoreResult> saved = items.stream().map(i -> i.saved)
                .sorted(Comparator.comparing(ScoreResult::getGroupKey).thenComparing(ScoreResult::getRankNo))
                .toList();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("competitionId", competitionId);
        summary.put("competitionName", comp.getName());
        summary.put("competitionStatus", newStatus);
        summary.put("total", regs.size());
        summary.put("scored", items.size());
        summary.put("skipped", skipped);
        summary.put("awardCounts", awardCounts);
        summary.put("calcTime", now.toString());
        summary.put("results", toVoList(saved));
        return summary;
    }

    @Override
    public PageResult<ResultVO> pageResults(ResultQuery query, boolean onlyMine) {
        LoginUser loginUser = UserContext.require();
        boolean student = !loginUser.isAdmin();
        Long userId = student || onlyMine ? loginUser.getUserId() : query.getUserId();
        List<ScoreResult> all = lambdaQuery()
                .eq(query.getCompetitionId() != null, ScoreResult::getCompetitionId, query.getCompetitionId())
                .eq(notBlank(query.getAwardLevel()), ScoreResult::getAwardLevel, query.getAwardLevel())
                .eq(notBlank(query.getTrack()), ScoreResult::getTrack, query.getTrack())
                .eq(notBlank(query.getGroupName()), ScoreResult::getGroupName, query.getGroupName())
                .eq(notBlank(query.getConsistency()), ScoreResult::getConsistency, query.getConsistency())
                .orderByDesc(ScoreResult::getCompetitionId).orderByAsc(ScoreResult::getGroupKey)
                .orderByAsc(ScoreResult::getRankNo)
                .list();
        List<ResultVO> vos = toVoList(all);
        // 数据权限：学生仅能查看本人项目、且竞赛处于“已公示/已结束”的成绩
        if (student) {
            Set<Long> visibleCompIds = competitionMapper.selectList(
                            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Competition>()
                                    .in(Competition::getStatus, List.of(BusinessConstants.COMP_PUBLICITY, BusinessConstants.COMP_FINISHED)))
                    .stream().map(Competition::getId).collect(Collectors.toSet());
            Long finalUserId = loginUser.getUserId();
            vos = vos.stream().filter(v -> visibleCompIds.contains(v.getCompetitionId()))
                    .filter(v -> {
                        Registration reg = v.getRegistrationId() == null ? null : registrationMapper.selectById(v.getRegistrationId());
                        return reg != null && reg.getUserId().equals(finalUserId);
                    }).toList();
        } else if (userId != null) {
            Long filterUserId = userId;
            vos = vos.stream().filter(v -> {
                Registration reg = registrationMapper.selectById(v.getRegistrationId());
                return reg != null && reg.getUserId().equals(filterUserId);
            }).toList();
        }
        if (notBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim().toLowerCase();
            vos = vos.stream().filter(v -> contains(v.getRegistrationCode(), kw)
                    || contains(v.getProjectName(), kw) || contains(v.getCompetitionName(), kw)
                    || contains(v.getLeaderName(), kw)).toList();
        }
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        int from = (int) Math.min((current - 1) * size, vos.size());
        int to = (int) Math.min(from + size, vos.size());
        return PageResult.of(new ArrayList<>(vos.subList(from, to)), vos.size(), current, size);
    }

    @Override
    public List<ResultVO> listByRegistration(Long registrationId) {
        List<ScoreResult> list = lambdaQuery().eq(ScoreResult::getRegistrationId, registrationId)
                .orderByDesc(ScoreResult::getId).list();
        return toVoList(list);
    }

    @Override
    public List<ResultVO> consistencyList(Long competitionId) {
        List<ScoreResult> list = lambdaQuery()
                .eq(competitionId != null, ScoreResult::getCompetitionId, competitionId)
                .eq(ScoreResult::getConsistency, "需复核")
                .orderByDesc(ScoreResult::getCompetitionId).orderByAsc(ScoreResult::getRankNo)
                .list();
        return toVoList(list);
    }

    @Override
    public byte[] exportCsv(Long competitionId) {
        if (competitionId == null) {
            throw new BusinessException("请选择要导出成绩的竞赛");
        }
        Competition comp = competitionMapper.selectById(competitionId);
        if (comp == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        List<ResultVO> rows = toVoList(lambdaQuery().eq(ScoreResult::getCompetitionId, competitionId)
                .orderByAsc(ScoreResult::getGroupKey).orderByAsc(ScoreResult::getRankNo).list());
        if (rows.isEmpty()) {
            throw new BusinessException("该竞赛尚未合成成绩，无法导出");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("竞赛名称,报名编号,项目名称,赛道,组别,学院,项目负责人,评审专家数,最低分,最高分,最大分差,是否去极值,最终得分,组内名次,组内项目数,获奖等级,一致性\n");
        for (ResultVO r : rows) {
            sb.append(csv(comp.getName())).append(',')
                    .append(csv(r.getRegistrationCode())).append(',')
                    .append(csv(r.getProjectName())).append(',')
                    .append(csv(r.getTrack())).append(',')
                    .append(csv(r.getGroupName())).append(',')
                    .append(csv(r.getCollege())).append(',')
                    .append(csv(r.getLeaderName())).append(',')
                    .append(r.getExpertCount()).append(',')
                    .append(r.getMinScore()).append(',')
                    .append(r.getMaxScore()).append(',')
                    .append(r.getDiff()).append(',')
                    .append(r.getRemoveExtreme() != null && r.getRemoveExtreme() == 1 ? "是" : "否").append(',')
                    .append(r.getFinalScore()).append(',')
                    .append(r.getRankNo()).append(',')
                    .append(r.getGroupTotal()).append(',')
                    .append(csv(r.getAwardLevel())).append(',')
                    .append(csv(r.getConsistency())).append('\n');
        }
        byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] body = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, out, 0, bom.length);
        System.arraycopy(body, 0, out, bom.length, body.length);
        return out;
    }

    private String csv(String text) {
        if (text == null) {
            return "";
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private List<ResultVO> toVoList(List<ScoreResult> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Registration> regMap = registrationMapper.selectBatchIds(
                        list.stream().map(ScoreResult::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
        Map<Long, Competition> compMap = competitionMapper.selectBatchIds(
                        list.stream().map(ScoreResult::getCompetitionId).distinct().toList())
                .stream().collect(Collectors.toMap(Competition::getId, Function.identity()));
        List<ResultVO> result = new ArrayList<>();
        for (ScoreResult sr : list) {
            ResultVO vo = new ResultVO();
            BeanUtils.copyProperties(sr, vo);
            Registration reg = regMap.get(sr.getRegistrationId());
            if (reg != null) {
                vo.setRegistrationCode(reg.getCode());
                vo.setProjectName(reg.getProjectName());
                vo.setCollege(reg.getCollege());
                vo.setLeaderName(reg.getLeaderName());
            }
            Competition comp = compMap.get(sr.getCompetitionId());
            vo.setCompetitionName(comp == null ? "" : comp.getName());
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

    /** 内部计算中间对象 */
    private static class CalcItem {
        final Registration reg;
        final int expertCount;
        final BigDecimal min;
        final BigDecimal max;
        final BigDecimal diff;
        final boolean removeExtreme;
        final BigDecimal finalScore;
        final String consistency;
        final String groupKey;
        int rankNo;
        int groupTotal;
        String awardLevel;
        ScoreResult saved;

        CalcItem(Registration reg, int expertCount, BigDecimal min, BigDecimal max, BigDecimal diff,
                 boolean removeExtreme, BigDecimal finalScore, String consistency, String groupKey) {
            this.reg = reg;
            this.expertCount = expertCount;
            this.min = min;
            this.max = max;
            this.diff = diff;
            this.removeExtreme = removeExtreme;
            this.finalScore = finalScore;
            this.consistency = consistency;
            this.groupKey = groupKey;
        }
    }
}
