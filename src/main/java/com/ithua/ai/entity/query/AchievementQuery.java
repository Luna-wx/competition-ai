package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 成果查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AchievementQuery extends PageQuery {

    /** 成果类型 */
    private String type;

    /** 状态 */
    private String status;

    /** 报名ID */
    private Long registrationId;

    /** 是否可转化 */
    private Integer convertible;

    /** 学院 */
    private String college;
}
