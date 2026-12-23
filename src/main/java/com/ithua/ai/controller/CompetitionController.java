package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.CompetitionDTO;
import com.ithua.ai.entity.dto.StatusDTO;
import com.ithua.ai.entity.po.CompetitionTrack;
import com.ithua.ai.entity.query.CompetitionQuery;
import com.ithua.ai.entity.vo.CompetitionVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.ICompetitionService;
import com.ithua.ai.service.ICompetitionTrackService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 竞赛发布与管理接口
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/competitions")
@RequiredArgsConstructor
public class CompetitionController {

    private final ICompetitionService competitionService;
    private final ICompetitionTrackService competitionTrackService;
    private final IOperationLogService operationLogService;

    /** 分页查询竞赛列表（学生可查看全部竞赛并了解名额与时间） */
    @GetMapping
    public Result<PageResult<CompetitionVO>> page(CompetitionQuery query) {
        return Result.success(competitionService.pageCompetitions(query));
    }

    /** 竞赛详情 */
    @GetMapping("/{id}")
    public Result<CompetitionVO> detail(@PathVariable Long id) {
        return Result.success(competitionService.detail(id));
    }

    /** 竞赛赛道配置列表 */
    @GetMapping("/{id}/tracks")
    public Result<List<CompetitionTrack>> tracks(@PathVariable Long id) {
        return Result.success(competitionTrackService.listByCompetition(id));
    }

    /** 发布竞赛（管理员） */
    @PostMapping
    @RequireRole
    public Result<CompetitionVO> create(@Valid @RequestBody CompetitionDTO dto) {
        CompetitionVO vo = competitionService.createCompetition(dto);
        operationLogService.record("发布竞赛", "发布竞赛「" + vo.getName() + "」（" + vo.getCode() + "），名额 " + vo.getQuota());
        return Result.success("竞赛发布成功", vo);
    }

    /** 修改竞赛信息（管理员） */
    @PutMapping("/{id}")
    @RequireRole
    public Result<CompetitionVO> update(@PathVariable Long id, @Valid @RequestBody CompetitionDTO dto) {
        CompetitionVO vo = competitionService.updateCompetition(id, dto);
        operationLogService.record("修改竞赛", "修改竞赛「" + vo.getName() + "」（" + vo.getCode() + "）");
        return Result.success("竞赛信息已更新", vo);
    }

    /** 删除竞赛（管理员） */
    @DeleteMapping("/{id}")
    @RequireRole
    public Result<Void> delete(@PathVariable Long id) {
        competitionService.deleteCompetition(id);
        operationLogService.record("删除竞赛", "删除竞赛 ID=" + id);
        return Result.success("竞赛已删除", null);
    }

    /** 竞赛状态流转（管理员）：筹备中 → 报名中 → 已满 → 评审中 → 已公示 → 已结束 */
    @PutMapping("/{id}/status")
    @RequireRole
    public Result<CompetitionVO> changeStatus(@PathVariable Long id, @Valid @RequestBody StatusDTO dto) {
        CompetitionVO vo = competitionService.changeStatus(id, dto.getStatus());
        operationLogService.record("竞赛状态流转", "竞赛「" + vo.getName() + "」状态变更为：" + vo.getStatus());
        return Result.success("竞赛状态已变更为：" + vo.getStatus(), vo);
    }
}
