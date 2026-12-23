package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.AppealDTO;
import com.ithua.ai.entity.dto.HandleDTO;
import com.ithua.ai.entity.po.ScoreAppeal;
import com.ithua.ai.entity.query.AppealQuery;
import com.ithua.ai.entity.vo.AppealVO;
import com.ithua.ai.entity.vo.PageResult;

import java.util.List;

/**
 * <p>
 * 成绩复核申请表 服务类：学生申请复核、管理员受理或驳回
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IScoreAppealService extends IService<ScoreAppeal> {

    /** 学生提交成绩复核申请 */
    AppealVO apply(AppealDTO dto);

    /** 分页查询复核申请（学生仅看本人，管理员可看全部） */
    PageResult<AppealVO> pageAppeals(AppealQuery query, boolean onlyMine);

    /** 管理员处理复核申请 */
    AppealVO handle(Long id, HandleDTO dto);

    /** 查询某项目的复核申请 */
    List<AppealVO> listByRegistration(Long registrationId);
}
