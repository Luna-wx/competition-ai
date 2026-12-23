package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 竞赛查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CompetitionQuery extends PageQuery {

    /** 竞赛类型 */
    private String type;

    /** 赛事级别 */
    private String level;

    /** 竞赛状态 */
    private String status;
}
