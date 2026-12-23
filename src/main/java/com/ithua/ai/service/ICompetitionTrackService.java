package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.po.CompetitionTrack;

import java.util.List;

/**
 * <p>
 * 竞赛赛道配置表 服务类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface ICompetitionTrackService extends IService<CompetitionTrack> {

    /** 查询某竞赛下的赛道配置（启用状态优先，按 ID 升序） */
    List<CompetitionTrack> listByCompetition(Long competitionId);
}
