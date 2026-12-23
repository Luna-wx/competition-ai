package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.entity.po.OperationLog;
import com.ithua.ai.entity.query.PageQuery;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.mapper.OperationLogMapper;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.util.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * 操作日志表 服务实现类
 * </p>
 * 日志写入失败不影响主业务执行。
 *
 * @author wx
 * @since 2026-12-23
 */
@Slf4j
@Service
public class OperationLogServiceImpl extends ServiceImpl<OperationLogMapper, OperationLog>
        implements IOperationLogService {

    @Override
    public void record(String action, String detail) {
        try {
            LoginUser user = UserContext.get();
            OperationLog log = new OperationLog()
                    .setUserId(user == null ? null : user.getUserId())
                    .setUsername(user == null ? "system" : user.getUsername())
                    .setAction(action)
                    .setDetail(detail == null ? "" : detail)
                    .setCreateTime(LocalDateTime.now());
            save(log);
        } catch (Exception e) {
            log.warn("操作日志记录失败：{}", e.getMessage());
        }
    }

    @Override
    public PageResult<OperationLog> pageLogs(PageQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        Page<OperationLog> page = lambdaQuery()
                .and(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        w -> w.like(OperationLog::getAction, query.getKeyword())
                                .or().like(OperationLog::getDetail, query.getKeyword())
                                .or().like(OperationLog::getUsername, query.getKeyword()))
                .orderByDesc(OperationLog::getId)
                .page(new Page<>(current, size));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
