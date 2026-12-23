package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.FollowDTO;
import com.ithua.ai.entity.dto.StageDTO;
import com.ithua.ai.entity.dto.TransformDTO;
import com.ithua.ai.entity.po.Achievement;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.FollowRecord;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.TransformTrack;
import com.ithua.ai.entity.query.TransformQuery;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.TransformVO;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.AchievementMapper;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.FollowRecordMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.TransformTrackMapper;
import com.ithua.ai.service.ITransformTrackService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 成果转化跟踪表 服务实现类
 * </p>
 * 转化阶段状态机：未启动 → 待对接 → 洽谈中 → 已签约 → 已落地；
 * 任意未结束阶段可终止为“已终止”；“已落地”“已终止”为终态，不可再流转。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class TransformTrackServiceImpl extends ServiceImpl<TransformTrackMapper, TransformTrack>
        implements ITransformTrackService {

    private final AchievementMapper achievementMapper;
    private final RegistrationMapper registrationMapper;
    private final CompetitionMapper competitionMapper;
    private final FollowRecordMapper followRecordMapper;

    @Override
    public PageResult<TransformVO> pageTransforms(TransformQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        List<TransformTrack> all = lambdaQuery()
                .eq(notBlank(query.getStage()), TransformTrack::getStage, query.getStage())
                .eq(query.getAchievementId() != null, TransformTrack::getAchievementId, query.getAchievementId())
                .eq(notBlank(query.getMode()), TransformTrack::getMode, query.getMode())
                .orderByDesc(TransformTrack::getId)
                .list();
        List<TransformVO> vos = toVoList(all);
        if (notBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim().toLowerCase();
            vos = vos.stream().filter(v -> contains(v.getCode(), kw) || contains(v.getPartner(), kw)
                    || contains(v.getAchievementName(), kw) || contains(v.getProjectName(), kw)).toList();
        }
        int from = (int) Math.min((current - 1) * size, vos.size());
        int to = (int) Math.min(from + size, vos.size());
        return PageResult.of(new ArrayList<>(vos.subList(from, to)), vos.size(), current, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TransformVO createTransform(TransformDTO dto) {
        Achievement achievement = achievementMapper.selectById(dto.getAchievementId());
        if (achievement == null) {
            throw new BusinessException("关联成果不存在");
        }
        if (BusinessConstants.ACHIEVEMENT_VOID.equals(achievement.getStatus())) {
            throw new BusinessException("已作废的成果不能建立转化跟踪");
        }
        if (achievement.getConvertible() == null || achievement.getConvertible() != 1) {
            throw new BusinessException("该成果登记为“不可转化”，不能建立转化跟踪");
        }
        String mode = notBlank(dto.getMode()) ? dto.getMode() : BusinessConstants.TRANSFORM_MODES.get(0);
        if (!BusinessConstants.TRANSFORM_MODES.contains(mode)) {
            throw new BusinessException("转化方式不合法，可选：" + String.join("、", BusinessConstants.TRANSFORM_MODES));
        }
        long seq = count() + 1;
        String code;
        do {
            code = "TF" + String.format("%05d", seq++);
        } while (lambdaQuery().eq(TransformTrack::getCode, code).count() > 0);
        LoginUser loginUser = UserContext.get();
        TransformTrack track = new TransformTrack()
                .setCode(code)
                .setAchievementId(achievement.getId())
                .setPartner(dto.getPartner().trim())
                .setMode(mode)
                .setAmount(dto.getAmount() == null ? BigDecimal.ZERO : dto.getAmount())
                .setStage(BusinessConstants.TRANSFORM_NOT_STARTED)
                .setFollowCount(0)
                .setFollower(notBlank(dto.getFollower()) ? dto.getFollower().trim()
                        : (loginUser == null ? "" : loginUser.getRealName()))
                .setCreateTime(LocalDateTime.now());
        save(track);
        return toVoList(List.of(track)).get(0);
    }

    @Override
    public TransformVO updateTransform(Long id, TransformDTO dto) {
        TransformTrack track = requireTrack(id);
        if (BusinessConstants.TRANSFORM_LANDED.equals(track.getStage())
                || BusinessConstants.TRANSFORM_TERMINATED.equals(track.getStage())) {
            throw new BusinessException("“" + track.getStage() + "”状态的转化跟踪不可修改");
        }
        if (notBlank(dto.getMode()) && !BusinessConstants.TRANSFORM_MODES.contains(dto.getMode())) {
            throw new BusinessException("转化方式不合法，可选：" + String.join("、", BusinessConstants.TRANSFORM_MODES));
        }
        track.setPartner(dto.getPartner().trim())
                .setMode(notBlank(dto.getMode()) ? dto.getMode() : track.getMode())
                .setAmount(dto.getAmount() == null ? track.getAmount() : dto.getAmount())
                .setFollower(notBlank(dto.getFollower()) ? dto.getFollower().trim() : track.getFollower());
        updateById(track);
        return toVoList(List.of(track)).get(0);
    }

    @Override
    public TransformVO changeStage(Long id, StageDTO dto) {
        TransformTrack track = requireTrack(id);
        String current = track.getStage();
        String target = dto.getStage();
        if (!BusinessConstants.TRANSFORM_STAGES.contains(target)) {
            throw new BusinessException("目标阶段不合法，可选：" + String.join("、", BusinessConstants.TRANSFORM_STAGES));
        }
        List<String> allowed = BusinessConstants.TRANSFORM_FLOW.getOrDefault(current, List.of());
        if (!allowed.contains(target)) {
            throw new BusinessException("转化阶段不能从“" + current + "”直接流转到“" + target + "”");
        }
        if (BusinessConstants.TRANSFORM_SIGNED.equals(target)
                && (track.getAmount() == null || track.getAmount().compareTo(BigDecimal.ZERO) <= 0)) {
            throw new BusinessException("进入“已签约”阶段前，请先填写大于 0 的合同金额");
        }
        track.setStage(target);
        updateById(track);
        return toVoList(List.of(track)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTransform(Long id) {
        TransformTrack track = requireTrack(id);
        followRecordMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FollowRecord>()
                .eq(FollowRecord::getTrackId, track.getId()));
        removeById(id);
    }

    @Override
    public List<FollowRecord> listFollows(Long trackId) {
        requireTrack(trackId);
        return followRecordMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<FollowRecord>()
                .eq(FollowRecord::getTrackId, trackId)
                .orderByDesc(FollowRecord::getFollowTime).orderByDesc(FollowRecord::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FollowRecord addFollow(Long trackId, FollowDTO dto) {
        TransformTrack track = requireTrack(trackId);
        if (BusinessConstants.TRANSFORM_TERMINATED.equals(track.getStage())) {
            throw new BusinessException("该转化跟踪已终止，不能新增跟进记录");
        }
        LoginUser loginUser = UserContext.get();
        String follower = notBlank(dto.getFollower()) ? dto.getFollower().trim()
                : (loginUser == null ? "" : loginUser.getRealName());
        LocalDateTime now = LocalDateTime.now();
        FollowRecord record = new FollowRecord()
                .setTrackId(trackId)
                .setContent(dto.getContent().trim())
                .setRemark(dto.getRemark())
                .setFollower(follower)
                .setFollowTime(now);
        followRecordMapper.insert(record);
        // 更新跟踪单跟进次数与最近跟进时间；首次跟进自动推进为“待对接”
        track.setFollowCount((track.getFollowCount() == null ? 0 : track.getFollowCount()) + 1)
                .setLastFollow(now);
        if (BusinessConstants.TRANSFORM_NOT_STARTED.equals(track.getStage())) {
            track.setStage(BusinessConstants.TRANSFORM_WAITING);
        }
        updateById(track);
        return record;
    }

    private TransformTrack requireTrack(Long id) {
        TransformTrack track = getById(id);
        if (track == null) {
            throw new BusinessException("成果转化跟踪记录不存在");
        }
        return track;
    }

    private List<TransformVO> toVoList(List<TransformTrack> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Achievement> achMap = achievementMapper.selectBatchIds(
                        list.stream().map(TransformTrack::getAchievementId).distinct().toList())
                .stream().collect(Collectors.toMap(Achievement::getId, Function.identity()));
        Map<Long, Registration> regMap = regMap(achMap);
        Map<Long, Competition> compMap = regMap.isEmpty() ? Map.of()
                : competitionMapper.selectBatchIds(regMap.values().stream()
                        .map(Registration::getCompetitionId).distinct().toList())
                .stream().collect(Collectors.toMap(Competition::getId, Function.identity()));
        List<TransformVO> result = new ArrayList<>();
        for (TransformTrack t : list) {
            TransformVO vo = new TransformVO();
            BeanUtils.copyProperties(t, vo);
            Achievement a = achMap.get(t.getAchievementId());
            if (a != null) {
                vo.setAchievementName(a.getName());
                vo.setAchievementType(a.getType());
                Registration reg = regMap.get(a.getRegistrationId());
                if (reg != null) {
                    vo.setProjectName(reg.getProjectName());
                    vo.setRegistrationCode(reg.getCode());
                    vo.setCollege(reg.getCollege());
                    Competition comp = compMap.get(reg.getCompetitionId());
                    vo.setCompetitionName(comp == null ? "" : comp.getName());
                }
            }
            result.add(vo);
        }
        return result;
    }

    private Map<Long, Registration> regMap(Map<Long, Achievement> achMap) {
        if (achMap.isEmpty()) {
            return Map.of();
        }
        return registrationMapper.selectBatchIds(
                        achMap.values().stream().map(Achievement::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
    }

    private boolean contains(String source, String keyword) {
        return source != null && source.toLowerCase().contains(keyword);
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
