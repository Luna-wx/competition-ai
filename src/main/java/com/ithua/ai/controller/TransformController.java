package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.FollowDTO;
import com.ithua.ai.entity.dto.StageDTO;
import com.ithua.ai.entity.dto.TransformDTO;
import com.ithua.ai.entity.po.FollowRecord;
import com.ithua.ai.entity.query.TransformQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.entity.vo.TransformVO;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.ITransformTrackService;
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
 * 成果转化跟踪接口（管理员）
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/transforms")
@RequireRole
@RequiredArgsConstructor
public class TransformController {

    private final ITransformTrackService transformTrackService;
    private final IOperationLogService operationLogService;

    /** 分页查询成果转化跟踪记录 */
    @GetMapping
    public Result<PageResult<TransformVO>> page(TransformQuery query) {
        return Result.success(transformTrackService.pageTransforms(query));
    }

    /** 建立成果转化跟踪 */
    @PostMapping
    public Result<TransformVO> create(@Valid @RequestBody TransformDTO dto) {
        TransformVO vo = transformTrackService.createTransform(dto);
        operationLogService.record("建立转化跟踪", "成果「" + vo.getAchievementName() + "」对接「" + vo.getPartner() + "」（" + vo.getCode() + "）");
        return Result.success("转化跟踪已建立，跟踪单号：" + vo.getCode(), vo);
    }

    /** 修改转化跟踪信息 */
    @PutMapping("/{id}")
    public Result<TransformVO> update(@PathVariable Long id, @Valid @RequestBody TransformDTO dto) {
        TransformVO vo = transformTrackService.updateTransform(id, dto);
        operationLogService.record("修改转化跟踪", "修改转化跟踪 " + vo.getCode());
        return Result.success("转化跟踪信息已更新", vo);
    }

    /** 转化阶段流转：未启动 → 待对接 → 洽谈中 → 已签约 → 已落地（或已终止） */
    @PutMapping("/{id}/stage")
    public Result<TransformVO> changeStage(@PathVariable Long id, @Valid @RequestBody StageDTO dto) {
        TransformVO vo = transformTrackService.changeStage(id, dto);
        operationLogService.record("转化阶段流转", "转化跟踪 " + vo.getCode() + " 阶段变更为：" + vo.getStage());
        return Result.success("转化阶段已变更为：" + vo.getStage(), vo);
    }

    /** 删除转化跟踪 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        transformTrackService.deleteTransform(id);
        operationLogService.record("删除转化跟踪", "删除转化跟踪 ID=" + id);
        return Result.success("转化跟踪已删除", null);
    }

    /** 跟进记录列表 */
    @GetMapping("/{id}/follows")
    public Result<List<FollowRecord>> follows(@PathVariable Long id) {
        return Result.success(transformTrackService.listFollows(id));
    }

    /** 新增跟进记录 */
    @PostMapping("/{id}/follows")
    public Result<FollowRecord> addFollow(@PathVariable Long id, @Valid @RequestBody FollowDTO dto) {
        FollowRecord record = transformTrackService.addFollow(id, dto);
        operationLogService.record("新增转化跟进", "转化跟踪 ID=" + id + " 新增跟进：" + record.getContent());
        return Result.success("跟进记录已新增", record);
    }
}
