package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.entity.po.FollowRecord;
import com.ithua.ai.mapper.FollowRecordMapper;
import com.ithua.ai.service.IFollowRecordService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 转化跟进记录表 服务实现类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
public class FollowRecordServiceImpl extends ServiceImpl<FollowRecordMapper, FollowRecord>
        implements IFollowRecordService {

    @Override
    public List<FollowRecord> listByTrack(Long trackId) {
        return lambdaQuery().eq(FollowRecord::getTrackId, trackId)
                .orderByDesc(FollowRecord::getFollowTime).orderByDesc(FollowRecord::getId).list();
    }
}
