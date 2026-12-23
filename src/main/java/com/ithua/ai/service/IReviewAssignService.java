package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.AssignDTO;
import com.ithua.ai.entity.po.ReviewAssign;
import com.ithua.ai.entity.query.AssignmentQuery;
import com.ithua.ai.entity.vo.AssignmentVO;
import com.ithua.ai.entity.vo.PageResult;

import java.util.List;

/**
 * <p>
 * 评审指派表 服务类：专家指派（回避校验 + 工作量均衡）、接受、退回
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IReviewAssignService extends IService<ReviewAssign> {

    /** 分页查询指派记录 */
    PageResult<AssignmentVO> pageAssignments(AssignmentQuery query);

    /** 查询某项目的全部指派记录 */
    List<AssignmentVO> listByRegistration(Long registrationId);

    /** 为参赛项目指派评审专家（未指定专家时按工作量由低到高自动均衡指派） */
    List<AssignmentVO> assignExperts(AssignDTO dto);

    /** 专家接受指派 */
    AssignmentVO accept(Long id);

    /** 专家退回指派 */
    AssignmentVO returnAssign(Long id, String reason);

    /** 删除指派（已提交评分的不可删除） */
    void deleteAssignment(Long id);
}
