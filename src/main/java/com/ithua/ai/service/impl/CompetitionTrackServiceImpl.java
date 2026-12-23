package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.entity.po.CompetitionTrack;
import com.ithua.ai.mapper.CompetitionTrackMapper;
import com.ithua.ai.service.ICompetitionTrackService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 竞赛赛道配置表 服务实现类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
public class CompetitionTrackServiceImpl extends ServiceImpl<CompetitionTrackMapper, CompetitionTrack>
        implements ICompetitionTrackService {

    @Override
    public List<CompetitionTrack> listByCompetition(Long competitionId) {
        return lambdaQuery()
                .eq(CompetitionTrack::getCompetitionId, competitionId)
                .orderByAsc(CompetitionTrack::getId)
                .list();
    }
}
