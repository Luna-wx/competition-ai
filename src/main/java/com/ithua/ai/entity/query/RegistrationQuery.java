package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 报名查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RegistrationQuery extends PageQuery {

    /** 所属竞赛 */
    private Long competitionId;

    /** 报名状态 */
    private String status;

    /** 赛道 */
    private String track;

    /** 组别 */
    private String groupName;

    /** 学院 */
    private String college;

    /** 学生用户ID */
    private Long userId;
}
