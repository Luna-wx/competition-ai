package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 统计分析与报表接口
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final IStatisticsService statisticsService;

    /** 管理员总览看板 */
    @GetMapping("/overview")
    @RequireRole
    public Result<Map<String, Object>> overview() {
        return Result.success(statisticsService.overview());
    }

    /** 学生个人概览看板 */
    @GetMapping("/student")
    public Result<Map<String, Object>> student() {
        return Result.success(statisticsService.studentOverview());
    }

    /** 竞赛列表（报表选择器） */
    @GetMapping("/competitions")
    public Result<List<Map<String, Object>>> competitions() {
        return Result.success(statisticsService.competitionSummaries());
    }

    /** 单竞赛统计报表 */
    @GetMapping("/competition/{competitionId}")
    @RequireRole
    public Result<Map<String, Object>> competition(@PathVariable Long competitionId) {
        return Result.success(statisticsService.competitionReport(competitionId));
    }

    /** 成果与转化报表（含专家工作量） */
    @GetMapping("/achievements")
    @RequireRole
    public Result<Map<String, Object>> achievements() {
        return Result.success(statisticsService.achievementReport());
    }
}
