package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.Competition;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 竞赛视图对象：附带赛道数与当前用户报名状态
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CompetitionVO extends Competition {

    private static final long serialVersionUID = 1L;

    /** 赛道数量 */
    private Integer trackCount;

    /** 当前登录用户是否已报名 */
    private Boolean myRegistered;

    /** 名额剩余 */
    private Integer quotaLeft;

    /** 当前是否可报名（状态、时间、名额综合判定） */
    private Boolean signupOpen;
}
