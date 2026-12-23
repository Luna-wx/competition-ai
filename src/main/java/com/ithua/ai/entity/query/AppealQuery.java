package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 复核查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppealQuery extends PageQuery {

    /** 状态 */
    private String status;

    /** 报名ID */
    private Long registrationId;

    /** 申请人 */
    private Long applicantId;
}
