package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.po.OperationLog;
import com.ithua.ai.entity.query.PageQuery;
import com.ithua.ai.entity.vo.PageResult;

/**
 * <p>
 * 操作日志表 服务类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IOperationLogService extends IService<OperationLog> {

    /** 记录当前登录用户的操作日志（无登录上下文时记为 system） */
    void record(String action, String detail);

    /** 分页查询操作日志 */
    PageResult<OperationLog> pageLogs(PageQuery query);
}
