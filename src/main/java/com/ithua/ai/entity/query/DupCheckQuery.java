package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 查重记录查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DupCheckQuery extends PageQuery {

    /** 所属竞赛 */
    private Long competitionId;

    /** 查重结论 */
    private String conclusion;

    /** 报名ID */
    private Long registrationId;
}
