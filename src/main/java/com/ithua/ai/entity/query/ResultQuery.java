package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 成绩查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ResultQuery extends PageQuery {

    /** 所属竞赛 */
    private Long competitionId;

    /** 获奖等级 */
    private String awardLevel;

    /** 赛道 */
    private String track;

    /** 组别 */
    private String groupName;

    /** 一致性标记 */
    private String consistency;

    /** 学生用户ID */
    private Long userId;
}
