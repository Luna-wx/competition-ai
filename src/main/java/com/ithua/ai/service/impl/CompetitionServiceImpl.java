package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.CompetitionDTO;
import com.ithua.ai.entity.dto.TrackDTO;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.CompetitionTrack;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.query.CompetitionQuery;
import com.ithua.ai.entity.vo.CompetitionVO;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.service.ICompetitionService;
import com.ithua.ai.service.ICompetitionTrackService;
import com.ithua.ai.service.IRegistrationService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 竞赛信息表 服务实现类
 * </p>
 * 竞赛状态机：筹备中 → 报名中 → 已满 → 评审中 → 已公示 → 已结束
 * 报名名额由 registered_count 记录，达到 quota 后自动置为“已满”并关闭报名。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class CompetitionServiceImpl extends ServiceImpl<CompetitionMapper, Competition> implements ICompetitionService {

    private final ICompetitionTrackService competitionTrackService;
    private final IRegistrationService registrationService;

    @Override
    public PageResult<CompetitionVO> pageCompetitions(CompetitionQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        Page<Competition> page = lambdaQuery()
                .and(notBlank(query.getKeyword()), w -> w.like(Competition::getName, query.getKeyword())
                        .or().like(Competition::getCode, query.getKeyword())
                        .or().like(Competition::getOrganizer, query.getKeyword()))
                .eq(notBlank(query.getType()), Competition::getType, query.getType())
                .eq(notBlank(query.getLevel()), Competition::getLevel, query.getLevel())
                .eq(notBlank(query.getStatus()), Competition::getStatus, query.getStatus())
                .orderByDesc(Competition::getId)
                .page(new Page<>(current, size));
        List<CompetitionVO> records = toVoList(page.getRecords());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public CompetitionVO detail(Long id) {
        Competition competition = getById(id);
        if (competition == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        return toVoList(List.of(competition)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CompetitionVO createCompetition(CompetitionDTO dto) {
        checkCompetition(dto);
        checkTracks(dto.getTracks());
        LocalDateTime now = LocalDateTime.now();
        String year = notBlank(dto.getYear()) ? dto.getYear().trim() : String.valueOf(dto.getStartTime().getYear());
        Competition competition = new Competition()
                .setCode(nextCode(year))
                .setName(dto.getName().trim())
                .setType(dto.getType())
                .setLevel(dto.getLevel())
                .setYear(year)
                .setOrganizer(dto.getOrganizer())
                .setStartTime(dto.getStartTime())
                .setEndTime(dto.getEndTime())
                .setSignupStart(dto.getSignupStart())
                .setSignupEnd(dto.getSignupEnd())
                .setSubmitDeadline(dto.getSubmitDeadline())
                .setQuota(dto.getQuota())
                .setRegisteredCount(0)
                .setRequirement(dto.getRequirement())
                .setLeaveNote(dto.getLeaveNote())
                .setDescription(dto.getDescription())
                .setStatus(BusinessConstants.COMP_PREPARING)
                .setCreateBy(UserContext.userId())
                .setCreateTime(now)
                .setUpdateTime(now);
        save(competition);
        saveTracks(competition.getId(), dto.getTracks(), false);
        return toVoList(List.of(competition)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CompetitionVO updateCompetition(Long id, CompetitionDTO dto) {
        Competition competition = getById(id);
        if (competition == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        if (BusinessConstants.COMP_REVIEWING.equals(competition.getStatus())
                || BusinessConstants.COMP_PUBLICITY.equals(competition.getStatus())
                || BusinessConstants.COMP_FINISHED.equals(competition.getStatus())) {
            throw new BusinessException("竞赛已进入" + competition.getStatus() + "阶段，不能再修改竞赛信息");
        }
        checkCompetition(dto);
        checkTracks(dto.getTracks());
        int registered = competition.getRegisteredCount() == null ? 0 : competition.getRegisteredCount();
        if (dto.getQuota() < registered) {
            throw new BusinessException("报名名额上限不能小于已报名人数 " + registered);
        }
        String status = competition.getStatus();
        // 修改名额后重新判定“已满”状态
        if (BusinessConstants.COMP_SIGNUP.equals(status) && registered >= dto.getQuota()) {
            status = BusinessConstants.COMP_FULL;
        } else if (BusinessConstants.COMP_FULL.equals(status) && registered < dto.getQuota()
                && LocalDateTime.now().isBefore(dto.getSignupEnd())
                && LocalDateTime.now().isAfter(dto.getSignupStart())) {
            status = BusinessConstants.COMP_SIGNUP;
        }
        competition.setName(dto.getName().trim())
                .setType(dto.getType())
                .setLevel(dto.getLevel())
                .setYear(notBlank(dto.getYear()) ? dto.getYear().trim() : competition.getYear())
                .setOrganizer(dto.getOrganizer())
                .setStartTime(dto.getStartTime())
                .setEndTime(dto.getEndTime())
                .setSignupStart(dto.getSignupStart())
                .setSignupEnd(dto.getSignupEnd())
                .setSubmitDeadline(dto.getSubmitDeadline())
                .setQuota(dto.getQuota())
                .setRequirement(dto.getRequirement())
                .setLeaveNote(dto.getLeaveNote())
                .setDescription(dto.getDescription())
                .setStatus(status)
                .setUpdateTime(LocalDateTime.now());
        updateById(competition);
        saveTracks(id, dto.getTracks(), true);
        return toVoList(List.of(competition)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCompetition(Long id) {
        Competition competition = getById(id);
        if (competition == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        long regCount = registrationService.lambdaQuery().eq(Registration::getCompetitionId, id).count();
        if (regCount > 0) {
            throw new BusinessException("该竞赛已有 " + regCount + " 条报名记录，不能删除，可将状态改为已结束");
        }
        competitionTrackService.lambdaUpdate().eq(CompetitionTrack::getCompetitionId, id).remove();
        removeById(id);
    }

    @Override
    public CompetitionVO changeStatus(Long id, String status) {
        Competition competition = getById(id);
        if (competition == null) {
            throw new BusinessException("竞赛不存在或已删除");
        }
        String current = competition.getStatus();
        if (status == null || !BusinessConstants.COMPETITION_STATUS_LIST.contains(status)) {
            throw new BusinessException("目标状态不合法，可选：" + String.join("、", BusinessConstants.COMPETITION_STATUS_LIST));
        }
        if (status.equals(current)) {
            throw new BusinessException("竞赛已处于“" + status + "”状态");
        }
        List<String> allowed = BusinessConstants.COMPETITION_FLOW.getOrDefault(current, List.of());
        if (!allowed.contains(status)) {
            throw new BusinessException("竞赛状态不能从“" + current + "”直接流转到“" + status + "”");
        }
        LocalDateTime now = LocalDateTime.now();
        if (BusinessConstants.COMP_SIGNUP.equals(status)) {
            if (competition.getSignupEnd() != null && now.isAfter(competition.getSignupEnd())) {
                throw new BusinessException("报名截止时间已过，不能开放报名");
            }
            int registered = competition.getRegisteredCount() == null ? 0 : competition.getRegisteredCount();
            if (registered >= competition.getQuota()) {
                throw new BusinessException("报名名额已满，不能开放报名");
            }
        }
        competition.setStatus(status).setUpdateTime(now);
        updateById(competition);
        return toVoList(List.of(competition)).get(0);
    }

    @Override
    public boolean isSignupOpen(Competition competition) {
        if (competition == null || !BusinessConstants.COMP_SIGNUP.equals(competition.getStatus())) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        if (competition.getSignupStart() != null && now.isBefore(competition.getSignupStart())) {
            return false;
        }
        if (competition.getSignupEnd() != null && now.isAfter(competition.getSignupEnd())) {
            return false;
        }
        int registered = competition.getRegisteredCount() == null ? 0 : competition.getRegisteredCount();
        return registered < competition.getQuota();
    }

    /* ---------------- 内部辅助方法 ---------------- */

    /** 生成竞赛编号：COMP + 年度 + 三位流水号 */
    private String nextCode(String year) {
        long seq = count() + 1;
        String code;
        do {
            code = "COMP" + year + String.format("%03d", seq++);
        } while (lambdaQuery().eq(Competition::getCode, code).count() > 0);
        return code;
    }

    private void checkCompetition(CompetitionDTO dto) {
        if (!BusinessConstants.COMPETITION_TYPES.contains(dto.getType())) {
            throw new BusinessException("竞赛类型不合法，可选：" + String.join("、", BusinessConstants.COMPETITION_TYPES));
        }
        if (!BusinessConstants.COMPETITION_LEVELS.contains(dto.getLevel())) {
            throw new BusinessException("赛事级别不合法，可选：" + String.join("、", BusinessConstants.COMPETITION_LEVELS));
        }
        if (!dto.getStartTime().isBefore(dto.getEndTime())) {
            throw new BusinessException("竞赛开始时间必须早于结束时间");
        }
        if (!dto.getSignupStart().isBefore(dto.getSignupEnd())) {
            throw new BusinessException("报名开始时间必须早于报名截止时间");
        }
        if (dto.getSubmitDeadline().isBefore(dto.getSignupEnd())) {
            throw new BusinessException("材料提交截止时间不能早于报名截止时间");
        }
    }

    private void checkTracks(List<TrackDTO> tracks) {
        if (tracks == null || tracks.isEmpty()) {
            return;
        }
        Set<String> keys = new HashSet<>();
        for (TrackDTO t : tracks) {
            String key = t.getName().trim() + "|" + t.getGroupName().trim();
            if (!keys.add(key)) {
                throw new BusinessException("赛道配置重复：" + t.getName() + " / " + t.getGroupName());
            }
        }
    }

    /**
     * 保存竞赛赛道配置
     *
     * @param replace 修改场景下为 true：更新已有赛道，新增缺少的赛道，删除未被报名引用的旧赛道
     */
    private void saveTracks(Long competitionId, List<TrackDTO> tracks, boolean replace) {
        List<CompetitionTrack> exists = competitionTrackService.listByCompetition(competitionId);
        Map<Long, CompetitionTrack> existMap = exists.stream().collect(Collectors.toMap(CompetitionTrack::getId, t -> t));
        Set<Long> keepIds = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        if (tracks != null) {
            for (TrackDTO dto : tracks) {
                if (dto.getId() != null && existMap.containsKey(dto.getId())) {
                    CompetitionTrack track = existMap.get(dto.getId());
                    track.setName(dto.getName().trim())
                            .setGroupName(dto.getGroupName().trim())
                            .setQuota(dto.getQuota())
                            .setWeightTemplate(dto.getWeightTemplate())
                            .setStatus(notBlank(dto.getStatus()) ? dto.getStatus() : "启用");
                    competitionTrackService.updateById(track);
                    keepIds.add(track.getId());
                } else {
                    CompetitionTrack track = new CompetitionTrack()
                            .setCompetitionId(competitionId)
                            .setName(dto.getName().trim())
                            .setGroupName(dto.getGroupName().trim())
                            .setQuota(dto.getQuota())
                            .setWeightTemplate(dto.getWeightTemplate())
                            .setStatus(notBlank(dto.getStatus()) ? dto.getStatus() : "启用")
                            .setCreateTime(now);
                    competitionTrackService.save(track);
                    keepIds.add(track.getId());
                }
            }
        }
        if (replace) {
            for (CompetitionTrack old : exists) {
                if (keepIds.contains(old.getId())) {
                    continue;
                }
                long used = registrationService.lambdaQuery()
                        .eq(Registration::getTrackId, old.getId()).count();
                if (used == 0) {
                    competitionTrackService.removeById(old.getId());
                }
            }
        }
    }

    private List<CompetitionVO> toVoList(List<Competition> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> ids = list.stream().map(Competition::getId).toList();
        // 批量统计赛道数
        Map<Long, Long> trackCounts = competitionTrackService.lambdaQuery()
                .in(CompetitionTrack::getCompetitionId, ids).list().stream()
                .collect(Collectors.groupingBy(CompetitionTrack::getCompetitionId, Collectors.counting()));
        // 批量判断当前用户报名情况
        Set<Long> myCompetitionIds = new HashSet<>();
        LoginUser user = UserContext.get();
        if (user != null) {
            registrationService.lambdaQuery()
                    .eq(Registration::getUserId, user.getUserId())
                    .in(Registration::getCompetitionId, ids)
                    .list()
                    .forEach(r -> myCompetitionIds.add(r.getCompetitionId()));
        }
        List<CompetitionVO> result = new ArrayList<>();
        for (Competition c : list) {
            CompetitionVO vo = new CompetitionVO();
            BeanUtils.copyProperties(c, vo);
            int quota = c.getQuota() == null ? 0 : c.getQuota();
            int registered = c.getRegisteredCount() == null ? 0 : c.getRegisteredCount();
            vo.setTrackCount(trackCounts.getOrDefault(c.getId(), 0L).intValue());
            vo.setMyRegistered(myCompetitionIds.contains(c.getId()));
            vo.setQuotaLeft(Math.max(quota - registered, 0));
            vo.setSignupOpen(isSignupOpen(c));
            result.add(vo);
        }
        return result;
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
