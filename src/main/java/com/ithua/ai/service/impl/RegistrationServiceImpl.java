package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.MemberDTO;
import com.ithua.ai.entity.dto.RegistrationDTO;
import com.ithua.ai.entity.po.Achievement;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.CompetitionTrack;
import com.ithua.ai.entity.po.FormReview;
import com.ithua.ai.entity.po.Material;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ScoreResult;
import com.ithua.ai.entity.po.TeamMember;
import com.ithua.ai.entity.po.User;
import com.ithua.ai.entity.query.RegistrationQuery;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.RegistrationVO;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.AchievementMapper;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.CompetitionTrackMapper;
import com.ithua.ai.mapper.FormReviewMapper;
import com.ithua.ai.mapper.MaterialMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.ScoreResultMapper;
import com.ithua.ai.mapper.UserMapper;
import com.ithua.ai.service.IRegistrationService;
import com.ithua.ai.service.ITeamMemberService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 竞赛报名（参赛项目）表 服务实现类
 * </p>
 * 核心业务规则（沿用原有学科竞赛评审系统）：
 * 1. 同一学生同一竞赛限报 1 个项目；
 * 2. 竞赛设置报名名额上限，名额已满时竞赛自动置为“已满”并关闭报名；
 * 3. 项目名称不少于 4 个字，项目简介不少于 80 个字；
 * 4. 团队 3—15 人，指导教师不超过 3 人；
 * 5. 形式审查退回补正次数上限 3 次。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl extends ServiceImpl<RegistrationMapper, Registration>
        implements IRegistrationService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String ADVISOR_SPLIT = "[、,，;；/\\s]+";

    private final ITeamMemberService teamMemberService;
    private final CompetitionMapper competitionMapper;
    private final CompetitionTrackMapper competitionTrackMapper;
    private final MaterialMapper materialMapper;
    private final FormReviewMapper formReviewMapper;
    private final ScoreResultMapper scoreResultMapper;
    private final AchievementMapper achievementMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<RegistrationVO> pageRegistrations(RegistrationQuery query, boolean onlyMine) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        LoginUser loginUser = UserContext.require();
        Long userId = onlyMine || !loginUser.isAdmin() ? loginUser.getUserId() : query.getUserId();
        Page<Registration> page = lambdaQuery()
                .eq(userId != null, Registration::getUserId, userId)
                .eq(query.getCompetitionId() != null, Registration::getCompetitionId, query.getCompetitionId())
                .eq(notBlank(query.getStatus()), Registration::getStatus, query.getStatus())
                .eq(notBlank(query.getTrack()), Registration::getTrack, query.getTrack())
                .eq(notBlank(query.getGroupName()), Registration::getGroupName, query.getGroupName())
                .eq(notBlank(query.getCollege()), Registration::getCollege, query.getCollege())
                .and(notBlank(query.getKeyword()), w -> w.like(Registration::getCode, query.getKeyword())
                        .or().like(Registration::getProjectName, query.getKeyword())
                        .or().like(Registration::getLeaderName, query.getKeyword())
                        .or().like(Registration::getTeamName, query.getKeyword()))
                .orderByDesc(Registration::getId)
                .page(new Page<>(current, size));
        List<RegistrationVO> records = toVoList(page.getRecords());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public RegistrationVO detail(Long id) {
        Registration reg = requireRegistration(id);
        checkViewPermission(reg);
        return toVoList(List.of(reg)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegistrationVO createRegistration(RegistrationDTO dto) {
        LoginUser loginUser = UserContext.require();
        if (loginUser.isAdmin()) {
            throw new BusinessException("仅学生账号可以报名参赛，管理员请使用学生账号报名");
        }
        Competition competition = competitionMapper.selectById(dto.getCompetitionId());
        if (competition == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        LocalDateTime now = LocalDateTime.now();
        // 1. 竞赛状态与报名时间窗口校验，名额已满时自动关闭报名
        checkCompetitionOpen(competition, now);
        // 2. 同一学生同一竞赛限报 1 项
        long dup = lambdaQuery().eq(Registration::getUserId, loginUser.getUserId())
                .eq(Registration::getCompetitionId, competition.getId()).count();
        if (dup > 0) {
            throw new BusinessException("您已报名该竞赛，同一竞赛每人限报 1 个项目");
        }
        // 3. 校验团队人数、指导教师、项目名称与简介
        validateProject(dto);

        // 4. 校验并匹配赛道/组别
        CompetitionTrack track = resolveTrack(competition.getId(), dto);
        String trackName = track != null ? track.getName() : trimToEmpty(dto.getTrack());
        String groupName = track != null ? track.getGroupName() : trimToEmpty(dto.getGroupName());
        String stage = notBlank(dto.getStage()) ? dto.getStage() : BusinessConstants.PROJECT_STAGES.get(0);
        if (!BusinessConstants.PROJECT_STAGES.contains(stage)) {
            throw new BusinessException("项目阶段不合法，可选：" + String.join("、", BusinessConstants.PROJECT_STAGES));
        }

        // 5. 写入报名（参赛项目）记录
        String year = notBlank(competition.getYear()) ? competition.getYear() : String.valueOf(now.getYear());
        Registration reg = new Registration()
                .setCode(nextCode(year))
                .setCompetitionId(competition.getId())
                .setTrackId(track != null ? track.getId() : dto.getTrackId())
                .setUserId(loginUser.getUserId())
                .setProjectName(dto.getProjectName().trim())
                .setTeamName(trimToEmpty(dto.getTeamName()))
                .setTrack(trackName)
                .setGroupName(groupName)
                .setCollege(notBlank(dto.getCollege()) ? dto.getCollege() : "")
                .setLeaderName(dto.getLeaderName().trim())
                .setAdvisor(trimToEmpty(dto.getAdvisor()))
                .setTeamSize(dto.getTeamSize())
                .setContactPhone(trimToEmpty(dto.getContactPhone()))
                .setIntro(dto.getIntro().trim())
                .setStage(stage)
                .setStatus(BusinessConstants.REG_PENDING)
                .setReturnCount(0)
                .setSignupTime(now)
                .setUpdateTime(now);
        save(reg);
        // 6. 保存团队成员
        teamMemberService.replaceMembers(reg.getId(), dto.getMembers());
        // 7. 占用报名名额；名额已满时自动把竞赛状态置为“已满”，关闭报名入口
        int oldCount = competition.getRegisteredCount() == null ? 0 : competition.getRegisteredCount();
        int newCount = oldCount + 1;
        boolean full = newCount >= competition.getQuota();
        competitionMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Competition>()
                .eq(Competition::getId, competition.getId())
                .set(Competition::getRegisteredCount, newCount)
                .set(full && BusinessConstants.COMP_SIGNUP.equals(competition.getStatus()), Competition::getStatus, BusinessConstants.COMP_FULL)
                .set(Competition::getUpdateTime, now));
        return toVoList(List.of(reg)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegistrationVO updateRegistration(Long id, RegistrationDTO dto) {
        Registration reg = requireRegistration(id);
        checkOwnerOrAdmin(reg);
        if (!BusinessConstants.REG_PENDING.equals(reg.getStatus())
                && !BusinessConstants.REG_RETURNED.equals(reg.getStatus())) {
            throw new BusinessException("当前报名状态为“" + reg.getStatus() + "”，不允许修改项目信息");
        }
        validateProject(dto);
        Competition competition = competitionMapper.selectById(reg.getCompetitionId());
        if (competition == null) {
            throw new BusinessException("所属竞赛不存在");
        }
        CompetitionTrack track = resolveTrack(reg.getCompetitionId(), dto);
        String stage = notBlank(dto.getStage()) ? dto.getStage() : reg.getStage();
        if (!BusinessConstants.PROJECT_STAGES.contains(stage)) {
            throw new BusinessException("项目阶段不合法，可选：" + String.join("、", BusinessConstants.PROJECT_STAGES));
        }
        reg.setProjectName(dto.getProjectName().trim())
                .setTeamName(trimToEmpty(dto.getTeamName()))
                .setTrackId(track != null ? track.getId() : reg.getTrackId())
                .setTrack(track != null ? track.getName() : trimToEmpty(dto.getTrack()))
                .setGroupName(track != null ? track.getGroupName() : trimToEmpty(dto.getGroupName()))
                .setCollege(notBlank(dto.getCollege()) ? dto.getCollege() : reg.getCollege())
                .setLeaderName(dto.getLeaderName().trim())
                .setAdvisor(trimToEmpty(dto.getAdvisor()))
                .setTeamSize(dto.getTeamSize())
                .setContactPhone(trimToEmpty(dto.getContactPhone()))
                .setIntro(dto.getIntro().trim())
                .setStage(stage)
                .setStatus(BusinessConstants.REG_PENDING)
                .setUpdateTime(LocalDateTime.now());
        updateById(reg);
        if (dto.getMembers() != null && !dto.getMembers().isEmpty()) {
            teamMemberService.replaceMembers(reg.getId(), dto.getMembers());
        }
        return toVoList(List.of(reg)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRegistration(Long id) {
        Registration reg = requireRegistration(id);
        checkOwnerOrAdmin(reg);
        if (!UserContext.isAdmin() && !BusinessConstants.REG_PENDING.equals(reg.getStatus())
                && !BusinessConstants.REG_RETURNED.equals(reg.getStatus())) {
            throw new BusinessException("项目已进入评审环节，不能撤回报名，请联系管理员");
        }
        long resultCount = scoreResultMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ScoreResult>()
                .eq(ScoreResult::getRegistrationId, id));
        if (resultCount > 0) {
            throw new BusinessException("该项目已合成评审成绩，不能删除报名记录");
        }
        // 清理关联数据：成员、材料、审查单、查重记录
        teamMemberService.lambdaUpdate().eq(TeamMember::getRegistrationId, id).remove();
        materialMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Material>()
                .eq(Material::getRegistrationId, id));
        formReviewMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FormReview>()
                .eq(FormReview::getRegistrationId, id));
        removeById(id);
        // 释放报名名额，并视情况重新开放报名
        Competition competition = competitionMapper.selectById(reg.getCompetitionId());
        if (competition != null) {
            int oldCount = competition.getRegisteredCount() == null ? 0 : competition.getRegisteredCount();
            int newCount = Math.max(oldCount - 1, 0);
            boolean reopen = BusinessConstants.COMP_FULL.equals(competition.getStatus())
                    && newCount < competition.getQuota()
                    && (competition.getSignupEnd() == null || LocalDateTime.now().isBefore(competition.getSignupEnd()));
            competitionMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Competition>()
                    .eq(Competition::getId, competition.getId())
                    .set(Competition::getRegisteredCount, newCount)
                    .set(reopen, Competition::getStatus, BusinessConstants.COMP_SIGNUP)
                    .set(Competition::getUpdateTime, LocalDateTime.now()));
        }
    }

    @Override
    public List<TeamMember> members(Long registrationId) {
        Registration reg = requireRegistration(registrationId);
        checkViewPermission(reg);
        return teamMemberService.listByRegistration(registrationId);
    }

    @Override
    public Map<String, Object> buildGrowth(Long userId) {
        LoginUser loginUser = UserContext.require();
        Long targetUserId = userId != null && loginUser.isAdmin() ? userId : loginUser.getUserId();
        User user = userMapper.selectById(targetUserId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        List<Registration> regs = lambdaQuery().eq(Registration::getUserId, targetUserId)
                .orderByDesc(Registration::getSignupTime).list();
        List<Map<String, Object>> projects = new ArrayList<>();
        List<Map<String, Object>> timeline = new ArrayList<>();
        int awardCount = 0;
        int materialCount = 0;
        int achievementCount = 0;
        double bestScore = 0;
        String bestAward = "暂无";
        for (Registration reg : regs) {
            Competition comp = competitionMapper.selectById(reg.getCompetitionId());
            String compName = comp == null ? "" : comp.getName();
            List<Material> materials = materialMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Material>()
                    .eq(Material::getRegistrationId, reg.getId()).orderByAsc(Material::getMaterialType));
            ScoreResult result = scoreResultMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ScoreResult>()
                    .eq(ScoreResult::getRegistrationId, reg.getId())
                    .orderByDesc(ScoreResult::getId).last("LIMIT 1"));
            List<Achievement> achievements = achievementMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Achievement>()
                    .eq(Achievement::getRegistrationId, reg.getId()).orderByDesc(Achievement::getObtainDate));
            materialCount += materials.size();
            achievementCount += achievements.size();
            boolean awarded = notBlank(reg.getAwardLevel()) && !BusinessConstants.GRADE_NONE.equals(reg.getAwardLevel());
            if (awarded) {
                awardCount++;
            }
            if (result != null && result.getFinalScore() != null
                    && result.getFinalScore().doubleValue() > bestScore) {
                bestScore = result.getFinalScore().doubleValue();
                bestAward = result.getAwardLevel();
            }
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("registrationId", reg.getId());
            pm.put("code", reg.getCode());
            pm.put("projectName", reg.getProjectName());
            pm.put("teamName", reg.getTeamName());
            pm.put("competitionId", reg.getCompetitionId());
            pm.put("competitionName", compName);
            pm.put("competitionType", comp == null ? "" : comp.getType());
            pm.put("track", reg.getTrack());
            pm.put("groupName", reg.getGroupName());
            pm.put("stage", reg.getStage());
            pm.put("status", reg.getStatus());
            pm.put("signupTime", format(reg.getSignupTime()));
            pm.put("finalScore", result == null ? reg.getFinalScore() : result.getFinalScore());
            pm.put("awardLevel", result == null ? reg.getAwardLevel() : result.getAwardLevel());
            pm.put("rankNo", result == null ? reg.getRankNo() : result.getRankNo());
            pm.put("materials", materials.stream().map(m -> {
                Map<String, Object> mm = new LinkedHashMap<>();
                mm.put("materialType", m.getMaterialType());
                mm.put("materialTypeName", BusinessConstants.MATERIAL_TYPE_NAMES.getOrDefault(m.getMaterialType(), m.getMaterialType()));
                mm.put("originalName", m.getOriginalName());
                mm.put("version", m.getVersion());
                mm.put("status", m.getStatus());
                mm.put("updateTime", format(m.getUpdateTime()));
                return mm;
            }).toList());
            pm.put("achievements", achievements.stream().map(a -> {
                Map<String, Object> am = new LinkedHashMap<>();
                am.put("code", a.getCode());
                am.put("name", a.getName());
                am.put("type", a.getType());
                am.put("status", a.getStatus());
                am.put("obtainDate", a.getObtainDate() == null ? "" : a.getObtainDate().toString());
                return am;
            }).toList());
            projects.add(pm);

            // 时间线节点：报名 → 材料提交 → 形式审查 → 成绩评定 → 成果形成
            addTimeline(timeline, reg.getSignupTime(), "报名参赛", "报名项目「" + reg.getProjectName() + "」，参加" + compName);
            for (Material m : materials) {
                addTimeline(timeline, m.getUpdateTime(), "提交材料",
                        "上传" + BusinessConstants.MATERIAL_TYPE_NAMES.getOrDefault(m.getMaterialType(), m.getMaterialType())
                                + "：" + m.getOriginalName() + "（v" + m.getVersion() + "）");
            }
            FormReview review = formReviewMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FormReview>()
                    .eq(FormReview::getRegistrationId, reg.getId()).orderByDesc(FormReview::getId).last("LIMIT 1"));
            if (review != null) {
                addTimeline(timeline, review.getReviewTime(), "形式审查",
                        "审查结论：" + review.getConclusion() + (notBlank(review.getOpinion()) ? "，" + review.getOpinion() : ""));
            }
            if (result != null) {
                addTimeline(timeline, result.getCalcTime(), "成绩评定",
                        "最终得分 " + result.getFinalScore() + " 分，组内第 " + result.getRankNo() + " 名，"
                                + (notBlank(result.getAwardLevel()) ? result.getAwardLevel() : "未获奖"));
            }
            for (Achievement a : achievements) {
                addTimeline(timeline, a.getCreateTime(), "形成成果",
                        "「" + a.getName() + "」登记为" + a.getType() + "，状态：" + a.getStatus());
            }
        }
        timeline.sort(Comparator.comparing((Map<String, Object> m) -> String.valueOf(m.get("time"))).reversed());
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("projectCount", regs.size());
        stats.put("awardCount", awardCount);
        stats.put("materialCount", materialCount);
        stats.put("achievementCount", achievementCount);
        stats.put("bestScore", bestScore);
        stats.put("bestAward", bestAward);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("student", Map.of(
                "userId", user.getId(),
                "username", user.getUsername(),
                "realName", user.getRealName() == null ? "" : user.getRealName(),
                "college", user.getCollege() == null ? "" : user.getCollege(),
                "studentNo", user.getStudentNo() == null ? "" : user.getStudentNo()));
        data.put("stats", stats);
        data.put("projects", projects);
        data.put("timeline", timeline);
        return data;
    }

    /* ---------------- 校验与转换辅助 ---------------- */

    private void addTimeline(List<Map<String, Object>> timeline, LocalDateTime time, String type, String content) {
        if (time == null) {
            return;
        }
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("time", time.toString());
        item.put("timeText", TIME_FMT.format(time));
        item.put("type", type);
        item.put("content", content);
        timeline.add(item);
    }

    /** 报名窗口校验：状态、起止时间、名额，名额满时同步置竞赛为“已满” */
    private void checkCompetitionOpen(Competition competition, LocalDateTime now) {
        int registered = competition.getRegisteredCount() == null ? 0 : competition.getRegisteredCount();
        if (BusinessConstants.COMP_SIGNUP.equals(competition.getStatus()) && registered >= competition.getQuota()) {
            // 修复历史脏数据：名额实际已满时自动关闭
            competitionMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Competition>()
                    .eq(Competition::getId, competition.getId())
                    .set(Competition::getStatus, BusinessConstants.COMP_FULL)
                    .set(Competition::getUpdateTime, now));
            throw new BusinessException("报名名额已满，报名已自动关闭");
        }
        switch (competition.getStatus()) {
            case BusinessConstants.COMP_PREPARING -> throw new BusinessException("竞赛尚未开放报名，请关注后续通知");
            case BusinessConstants.COMP_FULL -> throw new BusinessException("报名名额已满，报名已自动关闭");
            case BusinessConstants.COMP_REVIEWING, BusinessConstants.COMP_PUBLICITY, BusinessConstants.COMP_FINISHED ->
                    throw new BusinessException("竞赛报名已结束，当前状态：" + competition.getStatus());
            default -> {
                // 报名中，继续校验时间窗口
            }
        }
        if (competition.getSignupStart() != null && now.isBefore(competition.getSignupStart())) {
            throw new BusinessException("报名尚未开始，开始时间：" + TIME_FMT.format(competition.getSignupStart()));
        }
        if (competition.getSignupEnd() != null && now.isAfter(competition.getSignupEnd())) {
            throw new BusinessException("报名已截止，截止时间：" + TIME_FMT.format(competition.getSignupEnd()));
        }
    }

    private void validateProject(RegistrationDTO dto) {
        String projectName = dto.getProjectName() == null ? "" : dto.getProjectName().trim();
        if (projectName.length() < BusinessConstants.MIN_NAME_LEN) {
            throw new BusinessException("项目名称不少于 " + BusinessConstants.MIN_NAME_LEN + " 个字");
        }
        String intro = dto.getIntro() == null ? "" : dto.getIntro().trim();
        if (intro.length() < BusinessConstants.MIN_INTRO_LEN) {
            throw new BusinessException("项目简介不少于 " + BusinessConstants.MIN_INTRO_LEN + " 个字，当前 " + intro.length() + " 个字");
        }
        if (dto.getTeamSize() < BusinessConstants.MIN_TEAM_SIZE || dto.getTeamSize() > BusinessConstants.MAX_TEAM_SIZE) {
            throw new BusinessException("团队人数需为 " + BusinessConstants.MIN_TEAM_SIZE + "—" + BusinessConstants.MAX_TEAM_SIZE + " 人");
        }
        List<MemberDTO> members = dto.getMembers();
        if (members == null || members.isEmpty()) {
            throw new BusinessException("请填写团队成员信息，成员数量需与团队人数一致");
        }
        if (members.size() != dto.getTeamSize()) {
            throw new BusinessException("团队成员数量（" + members.size() + " 人）需与团队人数（" + dto.getTeamSize() + " 人）一致");
        }
        Set<String> names = members.stream().map(m -> m.getName().trim()).collect(Collectors.toSet());
        if (names.size() != members.size()) {
            throw new BusinessException("团队成员姓名不能重复");
        }
        if (notBlank(dto.getAdvisor())) {
            String[] advisors = dto.getAdvisor().trim().split(ADVISOR_SPLIT);
            long count = java.util.Arrays.stream(advisors).filter(a -> !a.isBlank()).count();
            if (count > BusinessConstants.MAX_TEACHERS) {
                throw new BusinessException("指导教师最多 " + BusinessConstants.MAX_TEACHERS + " 人");
            }
        }
    }

    /** 解析赛道：优先按 trackId，其次按 赛道名称+组别 匹配；竞赛未配置赛道时允许自由填写 */
    private CompetitionTrack resolveTrack(Long competitionId, RegistrationDTO dto) {
        List<CompetitionTrack> tracks = competitionTrackMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CompetitionTrack>()
                        .eq(CompetitionTrack::getCompetitionId, competitionId)
                        .eq(CompetitionTrack::getStatus, "启用"));
        if (dto.getTrackId() != null) {
            CompetitionTrack track = tracks.stream().filter(t -> t.getId().equals(dto.getTrackId())).findFirst()
                    .orElseThrow(() -> new BusinessException("所选赛道不存在或已停用"));
            return track;
        }
        if (tracks.isEmpty()) {
            if (!notBlank(dto.getTrack())) {
                throw new BusinessException("请填写参赛赛道");
            }
            return null;
        }
        CompetitionTrack matched = tracks.stream()
                .filter(t -> t.getName().equals(trimToEmpty(dto.getTrack()))
                        && (!notBlank(dto.getGroupName()) || t.getGroupName().equals(dto.getGroupName().trim())))
                .findFirst().orElse(null);
        if (matched == null) {
            throw new BusinessException("请选择该竞赛已配置的赛道与组别");
        }
        return matched;
    }

    private Registration requireRegistration(Long id) {
        Registration reg = getById(id);
        if (reg == null) {
            throw new BusinessException("报名记录不存在");
        }
        return reg;
    }

    private void checkOwnerOrAdmin(Registration reg) {
        LoginUser user = UserContext.require();
        if (!user.isAdmin() && !reg.getUserId().equals(user.getUserId())) {
            throw new BusinessException(403, "只能操作本人的报名记录");
        }
    }

    private void checkViewPermission(Registration reg) {
        LoginUser user = UserContext.require();
        if (!user.isAdmin() && !reg.getUserId().equals(user.getUserId())) {
            throw new BusinessException(403, "无权查看他人的报名信息");
        }
    }

    /** 生成报名编号：PRJ + 年度 + 三位流水号 */
    private String nextCode(String year) {
        long seq = count() + 1;
        String code;
        do {
            code = "PRJ" + year + String.format("%03d", seq++);
        } while (lambdaQuery().eq(Registration::getCode, code).count() > 0);
        return code;
    }

    /** 批量把报名实体转换为视图对象 */
    private List<RegistrationVO> toVoList(List<Registration> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> ids = list.stream().map(Registration::getId).toList();
        Set<Long> compIds = list.stream().map(Registration::getCompetitionId).collect(Collectors.toSet());
        Set<Long> userIds = list.stream().map(Registration::getUserId).collect(Collectors.toSet());
        Map<Long, Competition> compMap = competitionMapper.selectBatchIds(compIds).stream()
                .collect(Collectors.toMap(Competition::getId, Function.identity()));
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, List<Material>> materialMap = materialMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Material>()
                                .in(Material::getRegistrationId, ids))
                .stream().collect(Collectors.groupingBy(Material::getRegistrationId));
        Map<Long, Long> memberCountMap = teamMemberService.lambdaQuery()
                .in(TeamMember::getRegistrationId, ids).list().stream()
                .collect(Collectors.groupingBy(TeamMember::getRegistrationId, Collectors.counting()));
        Map<Long, FormReview> reviewMap = new HashMap<>();
        for (FormReview fr : formReviewMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FormReview>()
                .in(FormReview::getRegistrationId, ids).orderByAsc(FormReview::getId))) {
            reviewMap.put(fr.getRegistrationId(), fr);
        }
        Set<Long> resultIds = scoreResultMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ScoreResult>()
                        .in(ScoreResult::getRegistrationId, ids))
                .stream().map(ScoreResult::getRegistrationId).collect(Collectors.toSet());
        LoginUser loginUser = UserContext.get();
        List<RegistrationVO> result = new ArrayList<>();
        for (Registration reg : list) {
            RegistrationVO vo = new RegistrationVO();
            BeanUtils.copyProperties(reg, vo);
            Competition comp = compMap.get(reg.getCompetitionId());
            if (comp != null) {
                vo.setCompetitionName(comp.getName());
                vo.setCompetitionType(comp.getType());
                vo.setCompetitionLevel(comp.getLevel());
                vo.setCompetitionStatus(comp.getStatus());
            }
            User u = userMap.get(reg.getUserId());
            vo.setUserUsername(u == null ? "" : u.getUsername());
            List<Material> materials = materialMap.getOrDefault(reg.getId(), List.of());
            vo.setMaterialCount(materials.size());
            vo.setMaterialTypes(materials.stream().map(Material::getMaterialType).filter(Objects::nonNull).toList());
            FormReview fr = reviewMap.get(reg.getId());
            if (fr != null) {
                vo.setFormConclusion(fr.getConclusion());
                vo.setFormOpinion(fr.getOpinion());
            }
            vo.setTeamMemberCount(memberCountMap.getOrDefault(reg.getId(), 0L).intValue());
            vo.setHasResult(resultIds.contains(reg.getId()));
            boolean editableStatus = BusinessConstants.REG_PENDING.equals(reg.getStatus())
                    || BusinessConstants.REG_RETURNED.equals(reg.getStatus());
            boolean owner = loginUser != null && (loginUser.isAdmin() || reg.getUserId().equals(loginUser.getUserId()));
            vo.setCanModify(editableStatus && owner);
            result.add(vo);
        }
        return result;
    }

    private String format(LocalDateTime time) {
        return time == null ? "" : TIME_FMT.format(time);
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }

    private String trimToEmpty(String text) {
        return text == null ? "" : text.trim();
    }
}
