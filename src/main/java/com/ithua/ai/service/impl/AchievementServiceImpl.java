package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.AchievementDTO;
import com.ithua.ai.entity.po.Achievement;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ScoreResult;
import com.ithua.ai.entity.po.TransformTrack;
import com.ithua.ai.entity.query.AchievementQuery;
import com.ithua.ai.entity.vo.AchievementVO;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.AchievementMapper;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.ScoreResultMapper;
import com.ithua.ai.mapper.TransformTrackMapper;
import com.ithua.ai.service.IAchievementService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 项目成果表 服务实现类
 * </p>
 * 成果登记规则：仅已完成评审（已合成成绩）的参赛项目可登记成果；成果状态：已登记 → 已核验 →（或）已作废。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class AchievementServiceImpl extends ServiceImpl<AchievementMapper, Achievement> implements IAchievementService {

    private final RegistrationMapper registrationMapper;
    private final CompetitionMapper competitionMapper;
    private final ScoreResultMapper scoreResultMapper;
    private final TransformTrackMapper transformTrackMapper;

    @Override
    public PageResult<AchievementVO> pageAchievements(AchievementQuery query, boolean onlyMine) {
        LoginUser loginUser = UserContext.require();
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        List<Achievement> all = lambdaQuery()
                .eq(notBlank(query.getType()), Achievement::getType, query.getType())
                .eq(notBlank(query.getStatus()), Achievement::getStatus, query.getStatus())
                .eq(query.getRegistrationId() != null, Achievement::getRegistrationId, query.getRegistrationId())
                .eq(query.getConvertible() != null, Achievement::getConvertible, query.getConvertible())
                .and(notBlank(query.getKeyword()), w -> w.like(Achievement::getName, query.getKeyword())
                        .or().like(Achievement::getCode, query.getKeyword())
                        .or().like(Achievement::getSignUnit, query.getKeyword()))
                .orderByDesc(Achievement::getId)
                .list();
        List<AchievementVO> vos = toVoList(all);
        // 数据权限与学院过滤
        if (!loginUser.isAdmin() || onlyMine) {
            Long userId = loginUser.getUserId();
            vos = vos.stream().filter(v -> {
                Registration reg = v.getRegistrationId() == null ? null : registrationMapper.selectById(v.getRegistrationId());
                return reg != null && reg.getUserId().equals(userId);
            }).toList();
        }
        if (notBlank(query.getCollege())) {
            vos = vos.stream().filter(v -> query.getCollege().equals(v.getCollege())).toList();
        }
        int from = (int) Math.min((current - 1) * size, vos.size());
        int to = (int) Math.min(from + size, vos.size());
        return PageResult.of(new ArrayList<>(vos.subList(from, to)), vos.size(), current, size);
    }

    @Override
    public AchievementVO detail(Long id) {
        Achievement achievement = getById(id);
        if (achievement == null) {
            throw new BusinessException("成果不存在");
        }
        return toVoList(List.of(achievement)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AchievementVO createAchievement(AchievementDTO dto) {
        Registration reg = registrationMapper.selectById(dto.getRegistrationId());
        if (reg == null) {
            throw new BusinessException("关联的参赛项目不存在");
        }
        long resultCount = scoreResultMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ScoreResult>()
                        .eq(ScoreResult::getRegistrationId, reg.getId()));
        if (resultCount == 0) {
            throw new BusinessException("该项目尚未完成评审并合成成绩，暂不能登记成果");
        }
        if (!BusinessConstants.ACHIEVEMENT_TYPES.contains(dto.getType())) {
            throw new BusinessException("成果类型不合法，可选：" + String.join("、", BusinessConstants.ACHIEVEMENT_TYPES));
        }
        long seq = count() + 1;
        String code;
        do {
            code = "AC" + String.format("%05d", seq++);
        } while (lambdaQuery().eq(Achievement::getCode, code).count() > 0);
        Achievement achievement = new Achievement()
                .setCode(code)
                .setRegistrationId(reg.getId())
                .setName(dto.getName().trim())
                .setType(dto.getType())
                .setObtainDate(dto.getObtainDate())
                .setSignUnit(notBlank(dto.getSignUnit()) ? dto.getSignUnit().trim() : reg.getCollege())
                .setConvertible(dto.getConvertible() == null ? 1 : dto.getConvertible())
                .setStatus(BusinessConstants.ACHIEVEMENT_REGISTERED)
                .setRemark(dto.getRemark())
                .setCreateTime(LocalDateTime.now());
        save(achievement);
        return toVoList(List.of(achievement)).get(0);
    }

    @Override
    public AchievementVO updateAchievement(Long id, AchievementDTO dto) {
        Achievement achievement = getById(id);
        if (achievement == null) {
            throw new BusinessException("成果不存在");
        }
        if (!BusinessConstants.ACHIEVEMENT_REGISTERED.equals(achievement.getStatus())) {
            throw new BusinessException("仅“已登记”状态的成果可以修改，当前状态：" + achievement.getStatus());
        }
        if (!BusinessConstants.ACHIEVEMENT_TYPES.contains(dto.getType())) {
            throw new BusinessException("成果类型不合法，可选：" + String.join("、", BusinessConstants.ACHIEVEMENT_TYPES));
        }
        achievement.setName(dto.getName().trim())
                .setType(dto.getType())
                .setObtainDate(dto.getObtainDate())
                .setSignUnit(dto.getSignUnit())
                .setConvertible(dto.getConvertible() == null ? achievement.getConvertible() : dto.getConvertible())
                .setRemark(dto.getRemark());
        updateById(achievement);
        return toVoList(List.of(achievement)).get(0);
    }

    @Override
    public AchievementVO verify(Long id) {
        Achievement achievement = getById(id);
        if (achievement == null) {
            throw new BusinessException("成果不存在");
        }
        if (!BusinessConstants.ACHIEVEMENT_REGISTERED.equals(achievement.getStatus())) {
            throw new BusinessException("仅“已登记”状态的成果可以核验，当前状态：" + achievement.getStatus());
        }
        achievement.setStatus(BusinessConstants.ACHIEVEMENT_VERIFIED);
        updateById(achievement);
        return toVoList(List.of(achievement)).get(0);
    }

    @Override
    public AchievementVO voidAchievement(Long id) {
        Achievement achievement = getById(id);
        if (achievement == null) {
            throw new BusinessException("成果不存在");
        }
        if (BusinessConstants.ACHIEVEMENT_VOID.equals(achievement.getStatus())) {
            throw new BusinessException("成果已作废");
        }
        long activeTracks = transformTrackMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TransformTrack>()
                        .eq(TransformTrack::getAchievementId, id)
                        .ne(TransformTrack::getStage, BusinessConstants.TRANSFORM_TERMINATED));
        if (activeTracks > 0) {
            throw new BusinessException("该成果存在 " + activeTracks + " 条未终止的转化跟踪记录，请先终止后再作废");
        }
        achievement.setStatus(BusinessConstants.ACHIEVEMENT_VOID);
        updateById(achievement);
        return toVoList(List.of(achievement)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAchievement(Long id) {
        Achievement achievement = getById(id);
        if (achievement == null) {
            throw new BusinessException("成果不存在");
        }
        if (!BusinessConstants.ACHIEVEMENT_REGISTERED.equals(achievement.getStatus())) {
            throw new BusinessException("仅“已登记”状态的成果可以删除，已核验或已作废的成果请保留记录");
        }
        long trackCount = transformTrackMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TransformTrack>()
                        .eq(TransformTrack::getAchievementId, id));
        if (trackCount > 0) {
            throw new BusinessException("该成果已建立转化跟踪记录，不能删除");
        }
        removeById(id);
    }

    private List<AchievementVO> toVoList(List<Achievement> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Registration> regMap = registrationMapper.selectBatchIds(
                        list.stream().map(Achievement::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
        Map<Long, Competition> compMap = competitionMapper.selectBatchIds(
                        regMap.values().stream().map(Registration::getCompetitionId).distinct().toList())
                .stream().collect(Collectors.toMap(Competition::getId, Function.identity()));
        Map<Long, TransformTrack> trackMap = transformTrackMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TransformTrack>()
                                .in(TransformTrack::getAchievementId, list.stream().map(Achievement::getId).toList())
                                .orderByDesc(TransformTrack::getId))
                .stream().collect(Collectors.toMap(TransformTrack::getAchievementId, t -> t, (a, b) -> a));
        List<AchievementVO> result = new ArrayList<>();
        for (Achievement a : list) {
            AchievementVO vo = new AchievementVO();
            BeanUtils.copyProperties(a, vo);
            Registration reg = regMap.get(a.getRegistrationId());
            if (reg != null) {
                vo.setRegistrationCode(reg.getCode());
                vo.setProjectName(reg.getProjectName());
                vo.setCollege(reg.getCollege());
                vo.setLeaderName(reg.getLeaderName());
                Competition comp = compMap.get(reg.getCompetitionId());
                vo.setCompetitionName(comp == null ? "" : comp.getName());
            }
            TransformTrack track = trackMap.get(a.getId());
            vo.setTransformStage(track == null ? "未启动" : track.getStage());
            result.add(vo);
        }
        return result;
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
