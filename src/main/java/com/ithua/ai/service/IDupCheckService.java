package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.po.DupCheck;
import com.ithua.ai.entity.query.DupCheckQuery;
import com.ithua.ai.entity.vo.PageResult;

import java.util.List;

/**
 * <p>
 * 查重记录表 服务类：基于项目简介的双重相似度查重
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IDupCheckService extends IService<DupCheck> {

    /**
     * 对某竞赛全部有效报名项目重新查重（与同竞赛其他项目两两比对）
     *
     * @param competitionId 竞赛ID
     * @return 本次写入的查重记录（每个项目仅保留综合相似度最高的一条）
     */
    List<DupCheck> scanCompetition(Long competitionId);

    /** 查询某项目最新的查重记录 */
    DupCheck latestByRegistration(Long registrationId);

    /** 分页查询查重记录 */
    PageResult<DupCheck> pageChecks(DupCheckQuery query);

    /** 查询某竞赛最新一次查重结果（每个项目一条） */
    List<DupCheck> listByCompetition(Long competitionId);
}
