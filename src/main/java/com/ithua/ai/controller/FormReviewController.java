package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.ReviewDTO;
import com.ithua.ai.entity.po.DupCheck;
import com.ithua.ai.entity.query.DupCheckQuery;
import com.ithua.ai.entity.query.FormReviewQuery;
import com.ithua.ai.entity.vo.FormReviewVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IDupCheckService;
import com.ithua.ai.service.IFormReviewService;
import com.ithua.ai.service.IOperationLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 形式审查与查重接口（管理员）
 *
 * @author wx
 */
@RestController
@RequestMapping("/api")
@RequireRole
@RequiredArgsConstructor
public class FormReviewController {

    private final IFormReviewService formReviewService;
    private final IDupCheckService dupCheckService;
    private final IOperationLogService operationLogService;

    /** 分页查询形式审查单 */
    @GetMapping("/form-reviews")
    public Result<PageResult<FormReviewVO>> page(FormReviewQuery query) {
        return Result.success(formReviewService.pageReviews(query));
    }

    /** 对某竞赛执行批量形式审查（自动规则校验 + 全量查重） */
    @PostMapping("/form-reviews/scan")
    public Result<Map<String, Object>> scan(@RequestParam Long competitionId) {
        Map<String, Object> result = formReviewService.scanCompetition(competitionId);
        operationLogService.record("形式审查", "批量形式审查竞赛「" + result.get("competitionName") + "」：扫描 "
                + result.get("scanned") + " 项，通过 " + result.get("passed") + "，退回补正 " + result.get("returned")
                + "，不通过 " + result.get("rejected"));
        return Result.success("形式审查完成：通过 " + result.get("passed") + " 项，退回补正 " + result.get("returned")
                + " 项，不通过 " + result.get("rejected") + " 项", result);
    }

    /** 对单个项目执行形式审查 */
    @PostMapping("/form-reviews/scan/{registrationId}")
    public Result<FormReviewVO> scanOne(@org.springframework.web.bind.annotation.PathVariable Long registrationId) {
        FormReviewVO vo = formReviewService.scanOne(registrationId);
        operationLogService.record("形式审查", "单项目形式审查「" + vo.getProjectName() + "」，结论：" + vo.getConclusion());
        return Result.success("审查完成，结论：" + vo.getConclusion(), vo);
    }

    /** 人工下达审查结论（覆盖自动结论） */
    @PostMapping("/form-reviews/manual")
    public Result<FormReviewVO> manual(@Valid @RequestBody ReviewDTO dto) {
        FormReviewVO vo = formReviewService.manualReview(dto);
        operationLogService.record("人工审查", "人工审查「" + vo.getProjectName() + "」，结论：" + vo.getConclusion());
        return Result.success("人工审查结论已提交：" + vo.getConclusion(), vo);
    }

    /** 查询某项目的审查历史 */
    @GetMapping("/form-reviews/by-registration/{registrationId}")
    public Result<List<FormReviewVO>> byRegistration(@org.springframework.web.bind.annotation.PathVariable Long registrationId) {
        return Result.success(formReviewService.listByRegistration(registrationId));
    }

    /** 分页查询查重记录 */
    @GetMapping("/dup-checks")
    public Result<PageResult<DupCheck>> dupPage(DupCheckQuery query) {
        return Result.success(dupCheckService.pageChecks(query));
    }

    /** 对某竞赛重新执行全量查重 */
    @PostMapping("/dup-checks/scan")
    public Result<List<DupCheck>> dupScan(@RequestParam Long competitionId) {
        List<DupCheck> list = dupCheckService.scanCompetition(competitionId);
        long high = list.stream().filter(c -> "高度疑似重复".equals(c.getConclusion())).count();
        long mid = list.stream().filter(c -> "需人工复核".equals(c.getConclusion())).count();
        operationLogService.record("查重扫描", "竞赛 ID=" + competitionId + " 全量查重：高度疑似重复 " + high + " 项，需人工复核 " + mid + " 项");
        return Result.success("查重完成：高度疑似重复 " + high + " 项，需人工复核 " + mid + " 项", list);
    }

    /** 查询某竞赛最新查重结果 */
    @GetMapping("/dup-checks/by-competition/{competitionId}")
    public Result<List<DupCheck>> dupByCompetition(@org.springframework.web.bind.annotation.PathVariable Long competitionId) {
        return Result.success(dupCheckService.listByCompetition(competitionId));
    }
}
