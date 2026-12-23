package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.ExpertDTO;
import com.ithua.ai.entity.po.Expert;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.ReviewAssign;
import com.ithua.ai.entity.query.ExpertQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.ExpertMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.ReviewAssignMapper;
import com.ithua.ai.service.IExpertService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 评审专家表 服务实现类
 * </p>
 * 专家回避规则（沿用原有评审系统）：出现以下任一情形，专家不得评审该项目：
 * 1. 专家所属单位与项目所属学院相同；
 * 2. 专家本人为该项目指导教师；
 * 3. 专家状态为“回避中”或“停用”。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class ExpertServiceImpl extends ServiceImpl<ExpertMapper, Expert> implements IExpertService {

    private final RegistrationMapper registrationMapper;
    private final ReviewAssignMapper reviewAssignMapper;

    @Override
    public PageResult<Expert> pageExperts(ExpertQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        Page<Expert> page = lambdaQuery()
                .and(notBlank(query.getKeyword()), w -> w.like(Expert::getName, query.getKeyword())
                        .or().like(Expert::getCode, query.getKeyword())
                        .or().like(Expert::getField, query.getKeyword())
                        .or().like(Expert::getUnit, query.getKeyword()))
                .eq(notBlank(query.getStatus()), Expert::getStatus, query.getStatus())
                .like(notBlank(query.getField()), Expert::getField, query.getField())
                .like(notBlank(query.getUnit()), Expert::getUnit, query.getUnit())
                .orderByAsc(Expert::getAssignCount).orderByAsc(Expert::getId)
                .page(new Page<>(current, size));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Expert createExpert(ExpertDTO dto) {
        LocalDateTime now = LocalDateTime.now();
        String status = notBlank(dto.getStatus()) ? dto.getStatus() : BusinessConstants.EXPERT_AVAILABLE;
        checkStatus(status);
        long seq = count() + 1;
        String code;
        do {
            code = "E" + String.format("%04d", seq++);
        } while (lambdaQuery().eq(Expert::getCode, code).count() > 0);
        Expert expert = new Expert()
                .setCode(code)
                .setName(dto.getName().trim())
                .setUnit(dto.getUnit())
                .setTitle(dto.getTitle())
                .setField(dto.getField())
                .setSessions(dto.getSessions() == null ? 0 : dto.getSessions())
                .setPhone(dto.getPhone())
                .setEmail(dto.getEmail())
                .setAssignCount(0)
                .setStatus(status)
                .setCreateTime(now);
        save(expert);
        return expert;
    }

    @Override
    public Expert updateExpert(Long id, ExpertDTO dto) {
        Expert expert = getById(id);
        if (expert == null) {
            throw new BusinessException("专家不存在");
        }
        String status = notBlank(dto.getStatus()) ? dto.getStatus() : expert.getStatus();
        checkStatus(status);
        expert.setName(dto.getName().trim())
                .setUnit(dto.getUnit())
                .setTitle(dto.getTitle())
                .setField(dto.getField())
                .setSessions(dto.getSessions() == null ? expert.getSessions() : dto.getSessions())
                .setPhone(dto.getPhone())
                .setEmail(dto.getEmail())
                .setStatus(status);
        updateById(expert);
        return expert;
    }

    @Override
    public void deleteExpert(Long id) {
        Expert expert = getById(id);
        if (expert == null) {
            throw new BusinessException("专家不存在");
        }
        long assignCount = reviewAssignMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReviewAssign>()
                        .eq(ReviewAssign::getExpertId, id));
        if (assignCount > 0) {
            throw new BusinessException("该专家已有 " + assignCount + " 条指派记录，不能删除，可将状态改为“停用”");
        }
        removeById(id);
    }

    @Override
    public String avoidReason(Long expertId, Long registrationId) {
        Expert expert = getById(expertId);
        if (expert == null) {
            return "专家不存在";
        }
        if (BusinessConstants.EXPERT_AVOIDING.equals(expert.getStatus())
                || BusinessConstants.EXPERT_DISABLED.equals(expert.getStatus())) {
            return "专家当前状态为“" + expert.getStatus() + "”";
        }
        Registration reg = registrationMapper.selectById(registrationId);
        if (reg == null) {
            return "参赛项目不存在";
        }
        if (notBlank(expert.getUnit()) && notBlank(reg.getCollege())
                && expert.getUnit().trim().equals(reg.getCollege().trim())) {
            return "专家所属单位与项目所属学院相同（" + reg.getCollege() + "）";
        }
        if (notBlank(reg.getAdvisor()) && reg.getAdvisor().contains(expert.getName())) {
            return "专家为本项目指导教师";
        }
        return null;
    }

    @Override
    public List<Map<String, Object>> workload() {
        List<Expert> experts = lambdaQuery().orderByAsc(Expert::getAssignCount).orderByAsc(Expert::getId).list();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Expert expert : experts) {
            List<ReviewAssign> assigns = reviewAssignMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReviewAssign>()
                            .eq(ReviewAssign::getExpertId, expert.getId()));
            long submitted = assigns.stream().filter(a -> BusinessConstants.ASSIGN_SUBMITTED.equals(a.getStatus())).count();
            long returned = assigns.stream().filter(a -> BusinessConstants.ASSIGN_RETURNED.equals(a.getStatus())).count();
            long pending = assigns.stream().filter(a -> BusinessConstants.ASSIGN_ASSIGNED.equals(a.getStatus())
                    || BusinessConstants.ASSIGN_ACCEPTED.equals(a.getStatus())).count();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("expertId", expert.getId());
            map.put("code", expert.getCode());
            map.put("name", expert.getName());
            map.put("unit", expert.getUnit());
            map.put("title", expert.getTitle());
            map.put("field", expert.getField());
            map.put("status", expert.getStatus());
            map.put("assignCount", assigns.size());
            map.put("submittedCount", submitted);
            map.put("pendingCount", pending);
            map.put("returnedCount", returned);
            result.add(map);
        }
        return result;
    }

    private void checkStatus(String status) {
        if (!BusinessConstants.EXPERT_AVAILABLE.equals(status)
                && !BusinessConstants.EXPERT_AVOIDING.equals(status)
                && !BusinessConstants.EXPERT_DISABLED.equals(status)) {
            throw new BusinessException("专家状态只能为：可用 / 回避中 / 停用");
        }
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
