package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.po.ScoreResult;
import com.ithua.ai.entity.query.ResultQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.ResultVO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 成绩合成与排名表 服务类：去极值均分、按赛道组别排名、获奖评定与导出
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IScoreResultService extends IService<ScoreResult> {

    /**
     * 合成某竞赛全部项目的评审成绩
     * <p>
     * 规则：每个项目至少 3 位专家提交评分方可合成；满 5 位专家时去掉一个最高分和一个最低分后取平均；
     * 组内专家评分最大分差超过 20 分标记“需复核”；按“赛道 + 组别”分组排名；
     * 获奖比例按组内项目数的一等奖 10%、二等奖 20%、三等奖 30% 评定。
     *
     * @return 合成汇总（合成项目数、跳过项目、获奖统计、成绩明细）
     */
    Map<String, Object> calcCompetition(Long competitionId);

    /** 分页查询成绩（学生仅可查看本人且已公示竞赛的成绩） */
    PageResult<ResultVO> pageResults(ResultQuery query, boolean onlyMine);

    /** 查询某项目的成绩 */
    List<ResultVO> listByRegistration(Long registrationId);

    /** 查询某竞赛中标记“需复核”的成绩项 */
    List<ResultVO> consistencyList(Long competitionId);

    /** 导出某竞赛成绩单（CSV，带 BOM 便于 Excel 打开） */
    byte[] exportCsv(Long competitionId);
}
