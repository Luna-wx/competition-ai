package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.AppealDTO;
import com.ithua.ai.entity.dto.HandleDTO;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ScoreAppeal;
import com.ithua.ai.entity.po.ScoreResult;
import com.ithua.ai.entity.po.User;
import com.ithua.ai.entity.query.AppealQuery;
import com.ithua.ai.entity.vo.AppealVO;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.ScoreAppealMapper;
import com.ithua.ai.mapper.ScoreResultMapper;
import com.ithua.ai.mapper.UserMapper;
import com.ithua.ai.service.IScoreAppealService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 成绩复核申请表 服务实现类
 * </p>
 * 申请规则：仅本人参赛项目、且竞赛成绩已公示（竞赛状态为“已公示”或“已结束”）、已合成成绩方可申请；
 * 同一项目同一时间仅允许一条“待处理”的复核申请。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class ScoreAppealServiceImpl extends ServiceImpl<ScoreAppealMapper, ScoreAppeal> implements IScoreAppealService {

    private final RegistrationMapper registrationMapper;
    private final CompetitionMapper competitionMapper;
    private final ScoreResultMapper scoreResultMapper;
    private final UserMapper userMapper;

    @Override
    public AppealVO apply(AppealDTO dto) {
        LoginUser loginUser = UserContext.require();
        Registration reg = registrationMapper.selectById(dto.getRegistrationId());
        if (reg == null) {
            throw new BusinessException("报名记录不存在");
        }
        if (!reg.getUserId().equals(loginUser.getUserId())) {
            throw new BusinessException(403, "只能为本人参赛项目申请成绩复核");
        }
        Competition comp = competitionMapper.selectById(reg.getCompetitionId());
        if (comp == null) {
            throw new BusinessException("所属竞赛不存在");
        }
        if (!BusinessConstants.COMP_PUBLICITY.equals(comp.getStatus())
                && !BusinessConstants.COMP_FINISHED.equals(comp.getStatus())) {
            throw new BusinessException("竞赛成绩尚未公示（当前状态：" + comp.getStatus() + "），暂不能申请复核");
        }
        long resultCount = scoreResultMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ScoreResult>()
                        .eq(ScoreResult::getRegistrationId, reg.getId()));
        if (resultCount == 0) {
            throw new BusinessException("该项目尚未合成评审成绩，无法申请复核");
        }
        long pending = lambdaQuery().eq(ScoreAppeal::getRegistrationId, reg.getId())
                .eq(ScoreAppeal::getStatus, BusinessConstants.APPEAL_PENDING).count();
        if (pending > 0) {
            throw new BusinessException("该项目已有待处理的复核申请，请耐心等待管理员处理");
        }
        ScoreAppeal appeal = new ScoreAppeal()
                .setCode("AP" + System.currentTimeMillis() + (int) (Math.random() * 90 + 10))
                .setRegistrationId(reg.getId())
                .setApplicantId(loginUser.getUserId())
                .setReason(dto.getReason().trim())
                .setStatus(BusinessConstants.APPEAL_PENDING)
                .setApplyTime(LocalDateTime.now());
        save(appeal);
        return toVoList(List.of(appeal)).get(0);
    }

    @Override
    public PageResult<AppealVO> pageAppeals(AppealQuery query, boolean onlyMine) {
        LoginUser loginUser = UserContext.require();
        Long applicantId = onlyMine || !loginUser.isAdmin() ? loginUser.getUserId() : query.getApplicantId();
        List<ScoreAppeal> all = lambdaQuery()
                .eq(applicantId != null, ScoreAppeal::getApplicantId, applicantId)
                .eq(notBlank(query.getStatus()), ScoreAppeal::getStatus, query.getStatus())
                .eq(query.getRegistrationId() != null, ScoreAppeal::getRegistrationId, query.getRegistrationId())
                .orderByDesc(ScoreAppeal::getId)
                .list();
        List<AppealVO> vos = toVoList(all);
        if (notBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim().toLowerCase();
            vos = vos.stream().filter(v -> contains(v.getCode(), kw) || contains(v.getRegistrationCode(), kw)
                    || contains(v.getProjectName(), kw) || contains(v.getApplicantName(), kw)).toList();
        }
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        int from = (int) Math.min((current - 1) * size, vos.size());
        int to = (int) Math.min(from + size, vos.size());
        return PageResult.of(new ArrayList<>(vos.subList(from, to)), vos.size(), current, size);
    }

    @Override
    public AppealVO handle(Long id, HandleDTO dto) {
        ScoreAppeal appeal = getById(id);
        if (appeal == null) {
            throw new BusinessException("复核申请不存在");
        }
        if (!BusinessConstants.APPEAL_PENDING.equals(appeal.getStatus())) {
            throw new BusinessException("该复核申请已处理，当前状态：" + appeal.getStatus());
        }
        String status = dto.getStatus();
        if (!BusinessConstants.APPEAL_ACCEPTED.equals(status) && !BusinessConstants.APPEAL_REJECTED.equals(status)) {
            throw new BusinessException("处理结果只能为：已受理 / 已驳回");
        }
        appeal.setStatus(status).setReply(dto.getReply().trim()).setHandleTime(LocalDateTime.now());
        updateById(appeal);
        return toVoList(List.of(appeal)).get(0);
    }

    @Override
    public List<AppealVO> listByRegistration(Long registrationId) {
        List<ScoreAppeal> list = lambdaQuery().eq(ScoreAppeal::getRegistrationId, registrationId)
                .orderByDesc(ScoreAppeal::getId).list();
        return toVoList(list);
    }

    private List<AppealVO> toVoList(List<ScoreAppeal> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Registration> regMap = registrationMapper.selectBatchIds(
                        list.stream().map(ScoreAppeal::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, r -> r));
        Map<Long, User> userMap = userMapper.selectBatchIds(
                        list.stream().map(ScoreAppeal::getApplicantId).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, Competition> compMap = competitionMapper.selectBatchIds(
                        regMap.values().stream().map(Registration::getCompetitionId).distinct().toList())
                .stream().collect(Collectors.toMap(Competition::getId, c -> c));
        List<AppealVO> result = new ArrayList<>();
        for (ScoreAppeal appeal : list) {
            AppealVO vo = new AppealVO();
            BeanUtils.copyProperties(appeal, vo);
            Registration reg = regMap.get(appeal.getRegistrationId());
            if (reg != null) {
                vo.setRegistrationCode(reg.getCode());
                vo.setProjectName(reg.getProjectName());
                Competition comp = compMap.get(reg.getCompetitionId());
                vo.setCompetitionName(comp == null ? "" : comp.getName());
            }
            User user = userMap.get(appeal.getApplicantId());
            vo.setApplicantName(user == null ? "" : user.getRealName());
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
