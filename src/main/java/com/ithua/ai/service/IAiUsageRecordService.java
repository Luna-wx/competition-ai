package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.po.AiUsageRecord;
import com.ithua.ai.entity.vo.PageResult;

import java.util.Map;

/**
 * AI 用量与计费流水服务接口
 *
 * @author wx
 */
public interface IAiUsageRecordService extends IService<AiUsageRecord> {

    /** 记录一条调用流水（失败不影响主流程） */
    void record(AiUsageRecord record);

    /** 分页查询指定用户的用量流水 */
    PageResult<AiUsageRecord> pageByUser(Long userId, String chatType, long current, long size);

    /** 汇总指定用户的累计调用次数、成功次数、tokens 与费用 */
    Map<String, Object> summary(Long userId);
}
