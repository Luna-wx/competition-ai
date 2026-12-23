package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.AssignDTO;
import com.ithua.ai.entity.query.AssignmentQuery;
import com.ithua.ai.entity.vo.AssignmentVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.IReviewAssignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 评审指派接口（管理员）
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/assignments")
@RequireRole
@RequiredArgsConstructor
public class ReviewAssignController {

    private final IReviewAssignService reviewAssignService;
    private final IOperationLogService operationLogService;

    /** 分页查询指派记录 */
    @GetMapping
    public Result<PageResult<AssignmentVO>> page(AssignmentQuery query) {
        return Result.success(reviewAssignService.pageAssignments(query));
    }

    /** 某项目的全部指派记录 */
    @GetMapping("/by-registration/{registrationId}")
    public Result<List<AssignmentVO>> byRegistration(@PathVariable Long registrationId) {
        return Result.success(reviewAssignService.listByRegistration(registrationId));
    }

    /** 为参赛项目指派评审专家（回避校验 + 工作量均衡） */
    @PostMapping
    public Result<List<AssignmentVO>> assign(@Valid @RequestBody AssignDTO dto) {
        List<AssignmentVO> list = reviewAssignService.assignExperts(dto);
        String names = list.stream().map(AssignmentVO::getExpertName).reduce((a, b) -> a + "、" + b).orElse("");
        String project = list.isEmpty() ? "" : list.get(0).getProjectName();
        operationLogService.record("指派专家", "项目「" + project + "」指派评审专家：" + names);
        return Result.success("已为项目「" + project + "」指派 " + list.size() + " 位评审专家：" + names, list);
    }

    /** 专家接受指派 */
    @PutMapping("/{id}/accept")
    public Result<AssignmentVO> accept(@PathVariable Long id) {
        AssignmentVO vo = reviewAssignService.accept(id);
        operationLogService.record("接受指派", "专家「" + vo.getExpertName() + "」接受评审项目「" + vo.getProjectName() + "」");
        return Result.success("专家已接受指派", vo);
    }

    /** 专家退回指派 */
    @PutMapping("/{id}/return")
    public Result<AssignmentVO> returnAssign(@PathVariable Long id, @RequestBody Map<String, String> body) {
        AssignmentVO vo = reviewAssignService.returnAssign(id, body == null ? null : body.get("reason"));
        operationLogService.record("退回指派", "专家「" + vo.getExpertName() + "」退回评审项目「" + vo.getProjectName() + "」");
        return Result.success("专家已退回指派", vo);
    }

    /** 删除指派 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        reviewAssignService.deleteAssignment(id);
        operationLogService.record("删除指派", "删除评审指派 ID=" + id);
        return Result.success("指派记录已删除", null);
    }
}
