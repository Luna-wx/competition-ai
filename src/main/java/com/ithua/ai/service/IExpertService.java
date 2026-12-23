package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.ExpertDTO;
import com.ithua.ai.entity.po.Expert;
import com.ithua.ai.entity.query.ExpertQuery;
import com.ithua.ai.entity.vo.PageResult;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 评审专家表 服务类：专家库维护、回避判定与工作量统计
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IExpertService extends IService<Expert> {

    /** 分页查询专家库 */
    PageResult<Expert> pageExperts(ExpertQuery query);

    /** 新增专家 */
    Expert createExpert(ExpertDTO dto);

    /** 修改专家信息 */
    Expert updateExpert(Long id, ExpertDTO dto);

    /** 删除专家（已有指派记录时禁止删除） */
    void deleteExpert(Long id);

    /**
     * 判定专家对某项目的回避事由
     *
     * @return 回避事由，不回避时返回 null
     */
    String avoidReason(Long expertId, Long registrationId);

    /** 专家工作量统计：已指派项目数、已提交评分数、已退回数 */
    List<Map<String, Object>> workload();
}
