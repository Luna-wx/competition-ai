package com.ithua.ai.tools;

import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.po.Achievement;
import com.ithua.ai.entity.po.AiKnowledge;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.CompetitionTrack;
import com.ithua.ai.entity.po.Material;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ScoreResult;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.service.IAchievementService;
import com.ithua.ai.service.IAiKnowledgeService;
import com.ithua.ai.service.ICompetitionService;
import com.ithua.ai.service.ICompetitionTrackService;
import com.ithua.ai.service.IMaterialService;
import com.ithua.ai.service.IRegistrationService;
import com.ithua.ai.service.IScoreResultService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 竞赛业务工具集（Spring AI Function Calling）
 * <p>
 * 智能问答中，大模型根据用户问题自主决定是否调用这里的方法查询系统实时数据，
 * 工具只做只读查询，且“我的报名 / 我的材料”等个人数据严格取自当前登录用户上下文，
 * 避免模型越权查询他人数据。
 *
 * @author wx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CompetitionTools {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int MAX_RESULT = 8;

    private final ICompetitionService competitionService;
    private final ICompetitionTrackService competitionTrackService;
    private final IRegistrationService registrationService;
    private final IMaterialService materialService;
    private final IScoreResultService scoreResultService;
    private final IAchievementService achievementService;
    private final IAiKnowledgeService aiKnowledgeService;

    /**
     * 查询竞赛列表（可按关键词、类型、状态过滤）
     */
    @Tool(description = "查询系统内的学科竞赛列表，返回竞赛名称、编号、类型、级别、状态、名额与剩余名额、报名起止时间、材料提交截止时间、主办单位等实时信息")
    public List<Map<String, Object>> queryCompetitions(
            @ToolParam(required = false, description = "竞赛名称、主办单位或编号关键词，可不填") String keyword,
            @ToolParam(required = false, description = "竞赛状态：筹备中/报名中/已满/评审中/已公示/已结束，可不填") String status,
            @ToolParam(required = false, description = "竞赛类型，如创新创业竞赛/学科专业竞赛/科技作品竞赛/社会实践竞赛，可不填") String type) {
        try {
            List<Competition> list = competitionService.lambdaQuery()
                    .and(keyword != null && !keyword.isBlank(),
                            w -> w.like(Competition::getName, keyword)
                                    .or().like(Competition::getOrganizer, keyword)
                                    .or().like(Competition::getCode, keyword))
                    .eq(status != null && !status.isBlank(), Competition::getStatus, status)
                    .eq(type != null && !type.isBlank(), Competition::getType, type)
                    .orderByDesc(Competition::getId)
                    .list();
            List<Map<String, Object>> result = new ArrayList<>();
            for (Competition c : list) {
                if (result.size() >= MAX_RESULT) {
                    break;
                }
                result.add(toCompetitionMap(c));
            }
            return result;
        } catch (Exception e) {
            log.warn("竞赛工具 queryCompetitions 执行失败：{}", e.getMessage());
            return List.of(Map.of("错误", "竞赛查询暂时不可用，请稍后重试"));
        }
    }

    /**
     * 查询竞赛详情（包含赛道、组别、时间安排、名额、参赛要求、公假说明）
     */
    @Tool(description = "根据竞赛编号、竞赛名称关键词或竞赛ID查询单个竞赛的详细信息，包括时间安排、参赛要求、公假说明、赛道与组别")
    public Map<String, Object> getCompetitionDetail(
            @ToolParam(description = "竞赛编号、竞赛名称关键词或竞赛ID") String key) {
        try {
            if (key == null || key.isBlank()) {
                return Map.of("错误", "请提供竞赛编号或名称");
            }
            Competition comp = null;
            try {
                comp = competitionService.getById(Long.parseLong(key.trim()));
            } catch (NumberFormatException ignore) {
                // 非数字按编号/名称查询
            }
            if (comp == null) {
                List<Competition> list = competitionService.lambdaQuery()
                        .and(w -> w.eq(Competition::getCode, key.trim())
                                .or().like(Competition::getName, key.trim()))
                        .orderByDesc(Competition::getId)
                        .list();
                if (list.isEmpty()) {
                    return Map.of("提示", "未查询到竞赛：" + key);
                }
                // 名称完全匹配优先
                comp = list.stream().filter(c -> key.trim().equals(c.getName())).findFirst().orElse(list.get(0));
            }
            Map<String, Object> map = toCompetitionMap(comp);
            List<CompetitionTrack> tracks = competitionTrackService.lambdaQuery()
                    .eq(CompetitionTrack::getCompetitionId, comp.getId())
                    .orderByAsc(CompetitionTrack::getId)
                    .list();
            List<Map<String, Object>> trackList = new ArrayList<>();
            for (CompetitionTrack t : tracks) {
                Map<String, Object> tm = new LinkedHashMap<>();
                tm.put("赛道名称", t.getName());
                tm.put("参赛组别", t.getGroupName());
                tm.put("赛道限额", t.getQuota());
                tm.put("评审权重模板", t.getWeightTemplate());
                tm.put("状态", t.getStatus());
                trackList.add(tm);
            }
            map.put("赛道配置", trackList);
            map.put("参赛要求", comp.getRequirement());
            map.put("公假说明", comp.getLeaveNote());
            map.put("竞赛简介", comp.getDescription());
            return map;
        } catch (Exception e) {
            log.warn("竞赛工具 getCompetitionDetail 执行失败：{}", e.getMessage());
            return Map.of("错误", "竞赛详情查询暂时不可用，请稍后重试");
        }
    }

    /**
     * 查询当前登录学生的报名记录
     */
    @Tool(description = "查询当前登录学生的报名（参赛项目）记录，返回报名编号、项目名称、所属竞赛、赛道、组别、状态、最终得分、获奖等级")
    public List<Map<String, Object>> queryMyRegistrations() {
        try {
            LoginUser user = UserContext.get();
            if (user == null) {
                return List.of(Map.of("提示", "当前未登录，无法查询个人报名记录"));
            }
            List<Registration> list = registrationService.lambdaQuery()
                    .eq(Registration::getUserId, user.getUserId())
                    .orderByDesc(Registration::getId)
                    .list();
            List<Map<String, Object>> result = new ArrayList<>();
            for (Registration reg : list) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("报名编号", reg.getCode());
                map.put("项目名称", reg.getProjectName());
                map.put("所属竞赛", competitionName(reg.getCompetitionId()));
                map.put("赛道", reg.getTrack());
                map.put("组别", reg.getGroupName());
                map.put("项目阶段", reg.getStage());
                map.put("审查/评审状态", reg.getStatus());
                map.put("最终得分", reg.getFinalScore());
                map.put("获奖等级", reg.getAwardLevel());
                map.put("退回补正次数", reg.getReturnCount());
                result.add(map);
            }
            return result;
        } catch (Exception e) {
            log.warn("竞赛工具 queryMyRegistrations 执行失败：{}", e.getMessage());
            return List.of(Map.of("错误", "报名记录查询暂时不可用"));
        }
    }

    /**
     * 查询当前登录学生已提交的参赛材料
     */
    @Tool(description = "查询当前登录学生已提交的参赛材料（商业计划书、参赛PPT、佐证材料），返回材料类型、文件名、版本、状态及所属项目")
    public List<Map<String, Object>> queryMyMaterials(
            @ToolParam(required = false, description = "报名编号或项目名称关键词，可不填；不填则查询全部报名项目") String projectKey) {
        try {
            LoginUser user = UserContext.get();
            if (user == null) {
                return List.of(Map.of("提示", "当前未登录，无法查询个人材料"));
            }
            List<Registration> regs = registrationService.lambdaQuery()
                    .eq(Registration::getUserId, user.getUserId())
                    .and(projectKey != null && !projectKey.isBlank(),
                            w -> w.like(Registration::getCode, projectKey).or().like(Registration::getProjectName, projectKey))
                    .list();
            if (regs.isEmpty()) {
                return List.of(Map.of("提示", "暂未查询到匹配的报名项目"));
            }
            List<Map<String, Object>> result = new ArrayList<>();
            for (Registration reg : regs) {
                List<Material> materials = materialService.lambdaQuery()
                        .eq(Material::getRegistrationId, reg.getId())
                        .orderByAsc(Material::getMaterialType)
                        .list();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("报名编号", reg.getCode());
                row.put("项目名称", reg.getProjectName());
                List<Map<String, Object>> items = new ArrayList<>();
                for (Material m : materials) {
                    Map<String, Object> mm = new LinkedHashMap<>();
                    mm.put("材料类型", BusinessConstants.MATERIAL_TYPE_NAMES.getOrDefault(m.getMaterialType(), m.getMaterialType()));
                    mm.put("文件名", m.getOriginalName());
                    mm.put("版本", "v" + m.getVersion());
                    mm.put("状态", m.getStatus());
                    mm.put("上传时间", formatTime(m.getUpdateTime()));
                    items.add(mm);
                }
                row.put("材料清单", items);
                row.put("材料数量", items.size());
                result.add(row);
            }
            return result;
        } catch (Exception e) {
            log.warn("竞赛工具 queryMyMaterials 执行失败：{}", e.getMessage());
            return List.of(Map.of("错误", "材料查询暂时不可用"));
        }
    }

    /**
     * 查询项目评审成绩
     */
    @Tool(description = "按报名编号或项目名称查询评审成绩、名次与获奖等级。学生只能查询自己报名的项目，管理员可查询全部项目")
    public List<Map<String, Object>> queryScore(
            @ToolParam(description = "报名编号或项目名称关键词") String projectKey) {
        try {
            LoginUser user = UserContext.get();
            if (projectKey == null || projectKey.isBlank()) {
                return List.of(Map.of("提示", "请提供报名编号或项目名称关键词"));
            }
            List<Registration> regs = registrationService.lambdaQuery()
                    .and(w -> w.like(Registration::getCode, projectKey).or().like(Registration::getProjectName, projectKey))
                    .list();
            if (regs.isEmpty()) {
                return List.of(Map.of("提示", "未查询到匹配的项目：" + projectKey));
            }
            List<Map<String, Object>> result = new ArrayList<>();
            for (Registration reg : regs) {
                if (user == null) {
                    continue;
                }
                if (!user.isAdmin() && !reg.getUserId().equals(user.getUserId())) {
                    continue;
                }
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("报名编号", reg.getCode());
                map.put("项目名称", reg.getProjectName());
                map.put("所属竞赛", competitionName(reg.getCompetitionId()));
                ScoreResult sr = scoreResultService.lambdaQuery()
                        .eq(ScoreResult::getRegistrationId, reg.getId())
                        .orderByDesc(ScoreResult::getId)
                        .last("LIMIT 1")
                        .one();
                if (sr == null) {
                    map.put("成绩", "尚未合成评审成绩（需至少 " + BusinessConstants.MIN_EXPERTS_FOR_RESULT + " 位专家提交评分）");
                } else {
                    map.put("赛道", sr.getTrack());
                    map.put("组别", sr.getGroupName());
                    map.put("评审专家数", sr.getExpertCount());
                    map.put("最终得分", sr.getFinalScore());
                    map.put("组内名次", sr.getRankNo() + " / " + sr.getGroupTotal());
                    map.put("获奖等级", sr.getAwardLevel());
                    map.put("分差复核提示", sr.getConsistency());
                }
                result.add(map);
            }
            if (result.isEmpty()) {
                return List.of(Map.of("提示", "仅能查询本人报名项目的成绩"));
            }
            return result;
        } catch (Exception e) {
            log.warn("竞赛工具 queryScore 执行失败：{}", e.getMessage());
            return List.of(Map.of("错误", "成绩查询暂时不可用"));
        }
    }

    /**
     * 查询项目成果（仅管理员）
     */
    @Tool(description = "查询系统登记的竞赛项目成果（专利、软件著作权、论文、获奖、工商注册、融资等）及转化阶段，仅管理员可用")
    public List<Map<String, Object>> queryAchievements(
            @ToolParam(required = false, description = "成果名称、类型或编号关键词，可不填") String keyword) {
        try {
            LoginUser user = UserContext.get();
            if (user == null || !user.isAdmin()) {
                return List.of(Map.of("提示", "项目成果数据仅管理员可查询"));
            }
            List<Achievement> list = achievementService.lambdaQuery()
                    .and(keyword != null && !keyword.isBlank(),
                            w -> w.like(Achievement::getName, keyword)
                                    .or().like(Achievement::getType, keyword)
                                    .or().like(Achievement::getCode, keyword))
                    .orderByDesc(Achievement::getId)
                    .list();
            List<Map<String, Object>> result = new ArrayList<>();
            for (Achievement a : list) {
                if (result.size() >= MAX_RESULT) {
                    break;
                }
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("成果编号", a.getCode());
                map.put("成果名称", a.getName());
                map.put("成果类型", a.getType());
                map.put("取得日期", a.getObtainDate() == null ? "" : a.getObtainDate().toString());
                map.put("署名单位", a.getSignUnit());
                map.put("是否可转化", a.getConvertible() != null && a.getConvertible() == 1 ? "是" : "否");
                map.put("状态", a.getStatus());
                result.add(map);
            }
            return result;
        } catch (Exception e) {
            log.warn("竞赛工具 queryAchievements 执行失败：{}", e.getMessage());
            return List.of(Map.of("错误", "成果查询暂时不可用"));
        }
    }

    /**
     * 检索竞赛知识库
     */
    @Tool(description = "检索系统竞赛知识库，获取报名规则、材料提交要求、形式审查与查重规则、评审评分与获奖规则、公假政策、系统使用说明等制度性知识")
    public List<Map<String, Object>> searchKnowledge(
            @ToolParam(description = "检索关键词，如：报名、名额、材料、截止时间、查重、评分、获奖、公假") String keyword) {
        try {
            List<AiKnowledge> list = aiKnowledgeService.lambdaQuery()
                    .eq(AiKnowledge::getStatus, 1)
                    .and(keyword != null && !keyword.isBlank(),
                            w -> w.like(AiKnowledge::getTitle, keyword)
                                    .or().like(AiKnowledge::getKeywords, keyword)
                                    .or().like(AiKnowledge::getContent, keyword)
                                    .or().like(AiKnowledge::getCategory, keyword))
                    .orderByAsc(AiKnowledge::getId)
                    .list();
            List<Map<String, Object>> result = new ArrayList<>();
            for (AiKnowledge k : list) {
                if (result.size() >= 5) {
                    break;
                }
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("标题", k.getTitle());
                map.put("分类", k.getCategory());
                map.put("内容", k.getContent());
                result.add(map);
            }
            return result;
        } catch (Exception e) {
            log.warn("竞赛工具 searchKnowledge 执行失败：{}", e.getMessage());
            return List.of(Map.of("错误", "知识库检索暂时不可用"));
        }
    }

    private String competitionName(Long competitionId) {
        if (competitionId == null) {
            return "";
        }
        Competition c = competitionService.getById(competitionId);
        return c == null ? "" : c.getName();
    }

    private Map<String, Object> toCompetitionMap(Competition c) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("竞赛编号", c.getCode());
        map.put("竞赛名称", c.getName());
        map.put("竞赛类型", c.getType());
        map.put("赛事级别", c.getLevel());
        map.put("主办单位", c.getOrganizer());
        map.put("状态", c.getStatus());
        int registered = c.getRegisteredCount() == null ? 0 : c.getRegisteredCount();
        int quota = c.getQuota() == null ? 0 : c.getQuota();
        map.put("名额上限", quota);
        map.put("已报名人数", registered);
        map.put("剩余名额", Math.max(quota - registered, 0));
        map.put("报名开始时间", formatTime(c.getSignupStart()));
        map.put("报名截止时间", formatTime(c.getSignupEnd()));
        map.put("材料提交截止时间", formatTime(c.getSubmitDeadline()));
        map.put("竞赛开始时间", formatTime(c.getStartTime()));
        map.put("竞赛结束时间", formatTime(c.getEndTime()));
        return map;
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "" : TIME_FMT.format(time);
    }
}
