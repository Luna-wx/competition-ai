package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 形式审查查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FormReviewQuery extends PageQuery {

    /** 所属竞赛 */
    private Long competitionId;

    /** 所属报名 */
    private Long registrationId;

    /** 审查结论 */
    private String conclusion;
}
