package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 专家查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ExpertQuery extends PageQuery {

    /** 专家状态 */
    private String status;

    /** 专业领域 */
    private String field;

    /** 所属单位 */
    private String unit;
}
