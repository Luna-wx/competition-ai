package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.ScoreDTO;
import com.ithua.ai.entity.query.ScoreQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.entity.vo.ScoreVO;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.IReviewScoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 评审评分接口（管理员代为录入专家评分）
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/scores")
@RequireRole
@RequiredArgsConstructor
public class ReviewScoreController {

    private final IReviewScoreService reviewScoreService;
    private final IOperationLogService operationLogService;

    /** 分页查询评分单 */
    @GetMapping
    public Result<PageResult<ScoreVO>> page(ScoreQuery query) {
        return Result.success(reviewScoreService.pageScores(query));
    }

    /** 提交专家评分：五维加权计算总分并回写指派状态为已提交 */
    @PostMapping
    public Result<ScoreVO> submit(@Valid @RequestBody ScoreDTO dto) {
        ScoreVO vo = reviewScoreService.submitScore(dto);
        operationLogService.record("提交评分", "专家「" + vo.getExpertName() + "」评审项目「" + vo.getProjectName()
                + "」，加权总分：" + vo.getTotal());
        return Result.success("评分已提交，加权总分：" + vo.getTotal(), vo);
    }

    /** 按指派单查询评分 */
    @GetMapping("/by-assign/{assignId}")
    public Result<ScoreVO> byAssign(@PathVariable Long assignId) {
        return Result.success(reviewScoreService.getByAssign(assignId));
    }

    /** 查询某项目的全部评分单 */
    @GetMapping("/by-registration/{registrationId}")
    public Result<List<ScoreVO>> byRegistration(@PathVariable Long registrationId) {
        return Result.success(reviewScoreService.listByRegistration(registrationId));
    }
}
