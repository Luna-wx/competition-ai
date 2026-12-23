package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 评分查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ScoreQuery extends PageQuery {

    /** 所属竞赛 */
    private Long competitionId;

    /** 参赛项目 */
    private Long registrationId;

    /** 专家ID */
    private Long expertId;

    /** 指派单ID */
    private Long assignId;

    /** 状态 */
    private String status;
}
