package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.FollowDTO;
import com.ithua.ai.entity.dto.StageDTO;
import com.ithua.ai.entity.dto.TransformDTO;
import com.ithua.ai.entity.po.FollowRecord;
import com.ithua.ai.entity.po.TransformTrack;
import com.ithua.ai.entity.query.TransformQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.TransformVO;

import java.util.List;

/**
 * <p>
 * 成果转化跟踪表 服务类：转化跟踪建立、阶段流转、跟进记录
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface ITransformTrackService extends IService<TransformTrack> {

    /** 分页查询成果转化跟踪记录 */
    PageResult<TransformVO> pageTransforms(TransformQuery query);

    /** 建立成果转化跟踪 */
    TransformVO createTransform(TransformDTO dto);

    /** 修改转化跟踪信息 */
    TransformVO updateTransform(Long id, TransformDTO dto);

    /** 转化阶段流转（按状态机校验） */
    TransformVO changeStage(Long id, StageDTO dto);

    /** 删除转化跟踪（同时删除跟进记录） */
    void deleteTransform(Long id);

    /** 查询某跟踪单的跟进记录 */
    List<FollowRecord> listFollows(Long trackId);

    /** 新增跟进记录（首次跟进时自动由“未启动”推进为“待对接”） */
    FollowRecord addFollow(Long trackId, FollowDTO dto);
}
