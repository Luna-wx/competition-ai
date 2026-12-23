package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 转化跟踪查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TransformQuery extends PageQuery {

    /** 转化阶段 */
    private String stage;

    /** 关联成果 */
    private Long achievementId;

    /** 转化方式 */
    private String mode;
}
