package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.ScoreDTO;
import com.ithua.ai.entity.po.ReviewScore;
import com.ithua.ai.entity.query.ScoreQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.ScoreVO;

import java.util.List;

/**
 * <p>
 * 评审评分单表 服务类：五维加权评分
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IReviewScoreService extends IService<ReviewScore> {

    /** 分页查询评分单 */
    PageResult<ScoreVO> pageScores(ScoreQuery query);

    /** 提交（或修正）专家评分：五维加权计算总分并回写指派状态 */
    ScoreVO submitScore(ScoreDTO dto);

    /** 按指派单查询评分单 */
    ScoreVO getByAssign(Long assignId);

    /** 查询某项目的全部已提交评分单 */
    List<ScoreVO> listByRegistration(Long registrationId);
}
