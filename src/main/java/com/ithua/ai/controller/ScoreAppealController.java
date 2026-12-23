package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.AppealDTO;
import com.ithua.ai.entity.dto.HandleDTO;
import com.ithua.ai.entity.query.AppealQuery;
import com.ithua.ai.entity.vo.AppealVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.IScoreAppealService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 成绩复核申请与处理接口
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/appeals")
@RequiredArgsConstructor
public class ScoreAppealController {

    private final IScoreAppealService scoreAppealService;
    private final IOperationLogService operationLogService;

    /** 学生提交成绩复核申请 */
    @PostMapping
    public Result<AppealVO> apply(@Valid @RequestBody AppealDTO dto) {
        AppealVO vo = scoreAppealService.apply(dto);
        operationLogService.record("成绩复核申请", "项目「" + vo.getProjectName() + "」申请成绩复核");
        return Result.success("复核申请已提交，等待管理员处理", vo);
    }

    /** 分页查询复核申请（学生仅看本人，管理员看全部） */
    @GetMapping
    public Result<PageResult<AppealVO>> page(AppealQuery query) {
        return Result.success(scoreAppealService.pageAppeals(query, false));
    }

    /** 管理员处理复核申请：已受理 / 已驳回 */
    @PutMapping("/{id}/handle")
    @RequireRole
    public Result<AppealVO> handle(@PathVariable Long id, @Valid @RequestBody HandleDTO dto) {
        AppealVO vo = scoreAppealService.handle(id, dto);
        operationLogService.record("处理成绩复核", "复核单 " + vo.getCode() + " 处理结果：" + vo.getStatus());
        return Result.success("复核申请已处理：" + vo.getStatus(), vo);
    }

    /** 某项目的复核记录 */
    @GetMapping("/by-registration/{registrationId}")
    public Result<List<AppealVO>> byRegistration(@PathVariable Long registrationId) {
        return Result.success(scoreAppealService.listByRegistration(registrationId));
    }
}
