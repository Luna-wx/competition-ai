package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通用分页查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class PageQuery {

    /** 页码，从 1 开始 */
    private Long current;

    /** 每页条数 */
    private Long size;

    /** 关键词 */
    private String keyword;
}
