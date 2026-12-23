package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.po.OperationLog;
import com.ithua.ai.entity.query.PageQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IOperationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统公共接口：健康检查、数据字典与操作日志
 *
 * @author wx
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SystemController {

    private final IOperationLogService operationLogService;

    /** 健康检查（放行，不需要登录） */
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("time", LocalDateTime.now().toString());
        data.put("system", "基于 Spring Boot 与 Spring AI 的学科竞赛管理服务系统");
        data.put("author", "wx");
        return Result.success(data);
    }

    /** 数据字典：前端下拉框与上传控件格式提示统一从这里获取 */
    @GetMapping("/system/dict")
    public Result<Map<String, Object>> dict() {
        Map<String, Object> dict = new LinkedHashMap<>();
        dict.put("competitionTypes", BusinessConstants.COMPETITION_TYPES);
        dict.put("competitionLevels", BusinessConstants.COMPETITION_LEVELS);
        dict.put("competitionStatusList", BusinessConstants.COMPETITION_STATUS_LIST);
        dict.put("registrationStatusList", BusinessConstants.REGISTRATION_STATUS_LIST);
        dict.put("projectStages", BusinessConstants.PROJECT_STAGES);
        dict.put("memberRoles", BusinessConstants.MEMBER_ROLES);
        dict.put("colleges", BusinessConstants.COLLEGES);
        dict.put("materialTypes", BusinessConstants.MATERIAL_TYPES);
        dict.put("materialTypeNames", BusinessConstants.MATERIAL_TYPE_NAMES);
        dict.put("materialExtRules", Map.of(
                BusinessConstants.MAT_BP, BusinessConstants.BP_EXTENSIONS,
                BusinessConstants.MAT_PPT, BusinessConstants.PPT_EXTENSIONS,
                BusinessConstants.MAT_PROOF, BusinessConstants.PROOF_EXTENSIONS));
        dict.put("awardLevels", BusinessConstants.AWARD_LEVELS);
        dict.put("achievementTypes", BusinessConstants.ACHIEVEMENT_TYPES);
        dict.put("transformModes", BusinessConstants.TRANSFORM_MODES);
        dict.put("transformStages", BusinessConstants.TRANSFORM_STAGES);
        dict.put("projectFlow", BusinessConstants.COMPETITION_FLOW);
        dict.put("transformFlow", BusinessConstants.TRANSFORM_FLOW);
        dict.put("limits", Map.of(
                "minTeamSize", BusinessConstants.MIN_TEAM_SIZE,
                "maxTeamSize", BusinessConstants.MAX_TEAM_SIZE,
                "maxTeachers", BusinessConstants.MAX_TEACHERS,
                "minNameLen", BusinessConstants.MIN_NAME_LEN,
                "minIntroLen", BusinessConstants.MIN_INTRO_LEN,
                "maxReturnCount", BusinessConstants.MAX_RETURN_COUNT,
                "defaultExperts", BusinessConstants.DEFAULT_EXPERTS_PER_PROJECT,
                "maxExperts", BusinessConstants.MAX_EXPERTS_PER_PROJECT,
                "dupHigh", BusinessConstants.DUP_HIGH,
                "dupMid", BusinessConstants.DUP_MID));
        dict.put("weights", Map.of(
                "innovation", BusinessConstants.W_INNOVATION,
                "commercial", BusinessConstants.W_COMMERCIAL,
                "team", BusinessConstants.W_TEAM,
                "social", BusinessConstants.W_SOCIAL,
                "presentation", BusinessConstants.W_PRESENTATION));
        return Result.success(dict);
    }

    /** 操作日志分页查询（仅管理员） */
    @GetMapping("/system/logs")
    @RequireRole
    public Result<PageResult<OperationLog>> logs(PageQuery query) {
        return Result.success(operationLogService.pageLogs(query));
    }
}
