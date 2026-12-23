package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.ReviewDTO;
import com.ithua.ai.entity.po.FormReview;
import com.ithua.ai.entity.query.FormReviewQuery;
import com.ithua.ai.entity.vo.FormReviewVO;
import com.ithua.ai.entity.vo.PageResult;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 材料形式审查单表 服务类：规则校验 + 查重结论汇总 + 审查结论
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IFormReviewService extends IService<FormReview> {

    /** 分页查询形式审查单 */
    PageResult<FormReviewVO> pageReviews(FormReviewQuery query);

    /** 管理员对某竞赛执行批量形式审查（含全量查重扫描） */
    Map<String, Object> scanCompetition(Long competitionId);

    /** 管理员对单个项目执行形式审查 */
    FormReviewVO scanOne(Long registrationId);

    /** 管理员人工下达审查结论（覆盖自动结论） */
    FormReviewVO manualReview(ReviewDTO dto);

    /** 查询某报名项目的全部审查单（按时间倒序） */
    List<FormReviewVO> listByRegistration(Long registrationId);
}
