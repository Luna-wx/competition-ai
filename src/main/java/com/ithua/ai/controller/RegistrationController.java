package com.ithua.ai.controller;

import com.ithua.ai.entity.dto.RegistrationDTO;
import com.ithua.ai.entity.po.TeamMember;
import com.ithua.ai.entity.query.RegistrationQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.RegistrationVO;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.IRegistrationService;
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
 * 竞赛报名（参赛项目）管理接口
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/registrations")
@RequiredArgsConstructor
public class RegistrationController {

    private final IRegistrationService registrationService;
    private final IOperationLogService operationLogService;

    /** 分页查询报名记录：学生仅能查看本人，管理员可查看全部并筛选 */
    @GetMapping
    public Result<PageResult<RegistrationVO>> page(RegistrationQuery query) {
        return Result.success(registrationService.pageRegistrations(query, false));
    }

    /** 我的报名记录 */
    @GetMapping("/my")
    public Result<PageResult<RegistrationVO>> my(RegistrationQuery query) {
        return Result.success(registrationService.pageRegistrations(query, true));
    }

    /** 报名详情（含团队成员、材料与审查结论） */
    @GetMapping("/{id}")
    public Result<RegistrationVO> detail(@PathVariable Long id) {
        return Result.success(registrationService.detail(id));
    }

    /** 团队成员列表 */
    @GetMapping("/{id}/members")
    public Result<List<TeamMember>> members(@PathVariable Long id) {
        return Result.success(registrationService.members(id));
    }

    /** 在线报名（学生） */
    @PostMapping
    public Result<RegistrationVO> create(@Valid @RequestBody RegistrationDTO dto) {
        RegistrationVO vo = registrationService.createRegistration(dto);
        operationLogService.record("竞赛报名", "报名项目「" + vo.getProjectName() + "」（" + vo.getCode() + "），竞赛：" + vo.getCompetitionName());
        return Result.success("报名成功，报名编号：" + vo.getCode(), vo);
    }

    /** 修改报名项目与团队成员（学生本人或管理员，限待审查/审查退回状态） */
    @PutMapping("/{id}")
    public Result<RegistrationVO> update(@PathVariable Long id, @Valid @RequestBody RegistrationDTO dto) {
        RegistrationVO vo = registrationService.updateRegistration(id, dto);
        operationLogService.record("修改报名信息", "修改项目「" + vo.getProjectName() + "」（" + vo.getCode() + "）");
        return Result.success("报名信息已更新，状态重置为待审查", vo);
    }

    /** 删除/撤回报名 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        registrationService.deleteRegistration(id);
        operationLogService.record("删除报名", "删除/撤回报名 ID=" + id + "，释放报名名额");
        return Result.success("报名已撤回，名额已释放", null);
    }

    /** 个人成长历程：历史参赛作品、参与记录与获奖成果时间线 */
    @GetMapping("/growth")
    public Result<Map<String, Object>> growth(@RequestParam(required = false) Long userId) {
        return Result.success(registrationService.buildGrowth(userId));
    }
}
