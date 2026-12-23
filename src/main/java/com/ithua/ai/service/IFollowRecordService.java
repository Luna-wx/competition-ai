package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.po.FollowRecord;

import java.util.List;

/**
 * <p>
 * 转化跟进记录表 服务类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IFollowRecordService extends IService<FollowRecord> {

    /** 查询某转化跟踪单的全部跟进记录（按时间倒序） */
    List<FollowRecord> listByTrack(Long trackId);
}
