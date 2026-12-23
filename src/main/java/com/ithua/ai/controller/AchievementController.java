package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.AchievementDTO;
import com.ithua.ai.entity.query.AchievementQuery;
import com.ithua.ai.entity.vo.AchievementVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IAchievementService;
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

/**
 * 项目成果登记与核验接口
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/achievements")
@RequiredArgsConstructor
public class AchievementController {

    private final IAchievementService achievementService;
    private final IOperationLogService operationLogService;

    /** 分页查询项目成果（学生仅看本人项目成果） */
    @GetMapping
    public Result<PageResult<AchievementVO>> page(AchievementQuery query) {
        return Result.success(achievementService.pageAchievements(query, false));
    }

    /** 成果详情 */
    @GetMapping("/{id}")
    public Result<AchievementVO> detail(@PathVariable Long id) {
        return Result.success(achievementService.detail(id));
    }

    /** 登记项目成果 */
    @PostMapping
    @RequireRole
    public Result<AchievementVO> create(@Valid @RequestBody AchievementDTO dto) {
        AchievementVO vo = achievementService.createAchievement(dto);
        operationLogService.record("登记成果", "登记成果「" + vo.getName() + "」（" + vo.getCode() + "），类型：" + vo.getType());
        return Result.success("成果登记成功，成果编号：" + vo.getCode(), vo);
    }

    /** 修改成果信息（仅已登记状态） */
    @PutMapping("/{id}")
    @RequireRole
    public Result<AchievementVO> update(@PathVariable Long id, @Valid @RequestBody AchievementDTO dto) {
        AchievementVO vo = achievementService.updateAchievement(id, dto);
        operationLogService.record("修改成果", "修改成果「" + vo.getName() + "」（" + vo.getCode() + "）");
        return Result.success("成果信息已更新", vo);
    }

    /** 成果核验 */
    @PutMapping("/{id}/verify")
    @RequireRole
    public Result<AchievementVO> verify(@PathVariable Long id) {
        AchievementVO vo = achievementService.verify(id);
        operationLogService.record("核验成果", "核验成果「" + vo.getName() + "」（" + vo.getCode() + "）");
        return Result.success("成果已核验", vo);
    }

    /** 成果作废 */
    @PutMapping("/{id}/void")
    @RequireRole
    public Result<AchievementVO> voidAchievement(@PathVariable Long id) {
        AchievementVO vo = achievementService.voidAchievement(id);
        operationLogService.record("作废成果", "作废成果「" + vo.getName() + "」（" + vo.getCode() + "）");
        return Result.success("成果已作废", vo);
    }

    /** 删除成果（仅已登记且无转化跟踪） */
    @DeleteMapping("/{id}")
    @RequireRole
    public Result<Void> delete(@PathVariable Long id) {
        achievementService.deleteAchievement(id);
        operationLogService.record("删除成果", "删除成果 ID=" + id);
        return Result.success("成果已删除", null);
    }
}
