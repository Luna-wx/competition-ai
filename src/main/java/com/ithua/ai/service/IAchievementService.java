package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.AchievementDTO;
import com.ithua.ai.entity.po.Achievement;
import com.ithua.ai.entity.query.AchievementQuery;
import com.ithua.ai.entity.vo.AchievementVO;
import com.ithua.ai.entity.vo.PageResult;

/**
 * <p>
 * 项目成果表 服务类：成果登记、核验与作废
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IAchievementService extends IService<Achievement> {

    /** 分页查询项目成果（学生仅看本人参赛项目形成的成果） */
    PageResult<AchievementVO> pageAchievements(AchievementQuery query, boolean onlyMine);

    /** 成果详情 */
    AchievementVO detail(Long id);

    /** 登记项目成果 */
    AchievementVO createAchievement(AchievementDTO dto);

    /** 修改成果信息（仅“已登记”状态可修改） */
    AchievementVO updateAchievement(Long id, AchievementDTO dto);

    /** 成果核验：已登记 → 已核验 */
    AchievementVO verify(Long id);

    /** 成果作废：已登记/已核验 → 已作废 */
    AchievementVO voidAchievement(Long id);

    /** 删除成果（仅已登记且无转化跟踪记录） */
    void deleteAchievement(Long id);
}
