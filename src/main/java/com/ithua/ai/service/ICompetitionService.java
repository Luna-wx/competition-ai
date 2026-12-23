package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.CompetitionDTO;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.query.CompetitionQuery;
import com.ithua.ai.entity.vo.CompetitionVO;
import com.ithua.ai.entity.vo.PageResult;

/**
 * <p>
 * 竞赛信息表 服务类：竞赛发布、修改、状态流转与名额管理
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface ICompetitionService extends IService<Competition> {

    /** 分页查询竞赛（附带名额剩余、是否可报名、当前用户是否已报名） */
    PageResult<CompetitionVO> pageCompetitions(CompetitionQuery query);

    /** 竞赛详情（附带统计字段） */
    CompetitionVO detail(Long id);

    /** 管理员发布竞赛（竞赛名称、时间、名额、参赛要求、公假说明、类型、截止提交时间、赛道） */
    CompetitionVO createCompetition(CompetitionDTO dto);

    /** 管理员修改竞赛信息 */
    CompetitionVO updateCompetition(Long id, CompetitionDTO dto);

    /** 管理员删除竞赛（已有报名记录时禁止删除） */
    void deleteCompetition(Long id);

    /** 管理员流转竞赛状态（按状态机校验） */
    CompetitionVO changeStatus(Long id, String status);

    /** 判断竞赛当前是否开放报名（状态、报名时间与名额综合判断） */
    boolean isSignupOpen(Competition competition);
}
