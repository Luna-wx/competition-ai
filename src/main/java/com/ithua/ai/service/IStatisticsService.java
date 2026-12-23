package com.ithua.ai.service;

import java.util.List;
import java.util.Map;

/**
 * 统计分析与报表服务：管理看板、竞赛报告、成果转化分析与学生个人概览
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IStatisticsService {

    /** 管理员总览看板 */
    Map<String, Object> overview();

    /** 学生个人概览看板 */
    Map<String, Object> studentOverview();

    /** 竞赛统计报表（学院/赛道/组别分布、材料齐全度、审查与评审进度、获奖结构） */
    Map<String, Object> competitionReport(Long competitionId);

    /** 竞赛列表（报表选择用） */
    List<Map<String, Object>> competitionSummaries();

    /** 项目成果与转化报表 */
    Map<String, Object> achievementReport();
}
