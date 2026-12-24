package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.entity.po.AiUsageRecord;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.mapper.AiUsageRecordMapper;
import com.ithua.ai.service.IAiUsageRecordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 用量与计费流水服务实现
 *
 * @author wx
 */
@Slf4j
@Service
public class AiUsageRecordServiceImpl extends ServiceImpl<AiUsageRecordMapper, AiUsageRecord>
        implements IAiUsageRecordService {

    @Override
    public void record(AiUsageRecord record) {
        try {
            save(record);
        } catch (Exception e) {
            log.warn("AI 用量流水保存失败：{}", e.getMessage());
        }
    }

    @Override
    public PageResult<AiUsageRecord> pageByUser(Long userId, String chatType, long current, long size) {
        long cur = current < 1 ? 1 : current;
        long sz = size < 1 ? 10 : Math.min(size, 100);
        Page<AiUsageRecord> page = lambdaQuery()
                .eq(userId != null, AiUsageRecord::getUserId, userId)
                .eq(chatType != null && !chatType.isBlank(), AiUsageRecord::getChatType, chatType)
                .orderByDesc(AiUsageRecord::getId)
                .page(new Page<>(cur, sz));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Map<String, Object> summary(Long userId) {
        Map<String, Object> map = new LinkedHashMap<>();
        List<AiUsageRecord> list = lambdaQuery()
                .eq(userId != null, AiUsageRecord::getUserId, userId)
                .list();
        int total = list.size();
        int success = 0;
        long tokens = 0;
        BigDecimal cost = BigDecimal.ZERO;
        for (AiUsageRecord r : list) {
            if (r.getSuccess() != null && r.getSuccess() == 1) {
                success++;
            }
            tokens += r.getTotalTokens() == null ? 0 : r.getTotalTokens();
            if (r.getCost() != null) {
                cost = cost.add(r.getCost());
            }
        }
        map.put("totalCalls", total);
        map.put("successCalls", success);
        map.put("totalTokens", tokens);
        map.put("totalCost", cost.setScale(4, BigDecimal.ROUND_HALF_UP));
        return map;
    }
}
