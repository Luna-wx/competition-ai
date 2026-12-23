package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.query.ResultQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.entity.vo.ResultVO;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.IScoreResultService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 成绩合成、排名与导出接口
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/results")
@RequiredArgsConstructor
public class ScoreResultController {

    private final IScoreResultService scoreResultService;
    private final IOperationLogService operationLogService;

    /** 分页查询成绩与排名（学生仅能查看本人且已公示竞赛的成绩） */
    @GetMapping
    public Result<PageResult<ResultVO>> page(ResultQuery query) {
        return Result.success(scoreResultService.pageResults(query, false));
    }

    /** 我的获奖与成绩 */
    @GetMapping("/my")
    public Result<PageResult<ResultVO>> my(ResultQuery query) {
        return Result.success(scoreResultService.pageResults(query, true));
    }

    /** 某项目的成绩记录 */
    @GetMapping("/by-registration/{registrationId}")
    public Result<List<ResultVO>> byRegistration(@PathVariable Long registrationId) {
        return Result.success(scoreResultService.listByRegistration(registrationId));
    }

    /** 管理员：合成某竞赛评审成绩（去极值均分、组内排名、获奖评定） */
    @PostMapping("/calc")
    @RequireRole
    public Result<Map<String, Object>> calc(@RequestParam Long competitionId) {
        Map<String, Object> result = scoreResultService.calcCompetition(competitionId);
        operationLogService.record("成绩合成", "竞赛「" + result.get("competitionName") + "」合成成绩：参与 " + result.get("total")
                + " 项，成功合成 " + result.get("scored") + " 项，竞赛状态变更为：" + result.get("competitionStatus"));
        return Result.success("成绩合成完成，共合成 " + result.get("scored") + " 个项目，竞赛已进入“" + result.get("competitionStatus") + "”", result);
    }

    /** 管理员：查询分差过大“需复核”的成绩项 */
    @GetMapping("/consistency")
    @RequireRole
    public Result<List<ResultVO>> consistency(@RequestParam Long competitionId) {
        return Result.success(scoreResultService.consistencyList(competitionId));
    }

    /** 管理员：导出竞赛成绩单（CSV） */
    @GetMapping("/export")
    @RequireRole
    public void export(@RequestParam Long competitionId, HttpServletResponse response) throws IOException {
        byte[] csv = scoreResultService.exportCsv(competitionId);
        String time = DateTimeFormatter.ofPattern("yyyyMMddHHmm").format(LocalDateTime.now());
        String fileName = "竞赛成绩单_" + competitionId + "_" + time + ".csv";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        response.setContentLength(csv.length);
        response.getOutputStream().write(csv);
        response.getOutputStream().flush();
        operationLogService.record("导出成绩单", "导出竞赛 ID=" + competitionId + " 成绩单");
    }
}
