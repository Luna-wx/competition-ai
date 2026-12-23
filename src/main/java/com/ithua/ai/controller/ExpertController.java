package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.ExpertDTO;
import com.ithua.ai.entity.po.Expert;
import com.ithua.ai.entity.query.ExpertQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IExpertService;
import com.ithua.ai.service.IOperationLogService;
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
 * 评审专家库接口（管理员）
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/experts")
@RequireRole
@RequiredArgsConstructor
public class ExpertController {

    private final IExpertService expertService;
    private final IOperationLogService operationLogService;

    /** 分页查询专家库 */
    @GetMapping
    public Result<PageResult<Expert>> page(ExpertQuery query) {
        return Result.success(expertService.pageExperts(query));
    }

    /** 新增专家 */
    @PostMapping
    public Result<Expert> create(@Valid @RequestBody ExpertDTO dto) {
        Expert expert = expertService.createExpert(dto);
        operationLogService.record("新增专家", "新增评审专家「" + expert.getName() + "」（" + expert.getCode() + "）");
        return Result.success("专家入库成功，编号：" + expert.getCode(), expert);
    }

    /** 修改专家 */
    @PutMapping("/{id}")
    public Result<Expert> update(@PathVariable Long id, @Valid @RequestBody ExpertDTO dto) {
        Expert expert = expertService.updateExpert(id, dto);
        operationLogService.record("修改专家", "修改评审专家「" + expert.getName() + "」（" + expert.getCode() + "）");
        return Result.success("专家信息已更新", expert);
    }

    /** 删除专家 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        expertService.deleteExpert(id);
        operationLogService.record("删除专家", "删除专家 ID=" + id);
        return Result.success("专家已删除", null);
    }

    /** 回避判定：查看专家对某项目是否存在回避事由 */
    @GetMapping("/{id}/avoid")
    public Result<Map<String, Object>> avoid(@PathVariable Long id, @RequestParam Long registrationId) {
        String reason = expertService.avoidReason(id, registrationId);
        return Result.success(Map.of("avoid", reason != null, "reason", reason == null ? "无需回避，可指派" : reason));
    }

    /** 专家工作量统计 */
    @GetMapping("/workload")
    public Result<List<Map<String, Object>>> workload() {
        return Result.success(expertService.workload());
    }
}
