package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.Achievement;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 项目成果视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AchievementVO extends Achievement {

    private static final long serialVersionUID = 1L;

    private String registrationCode;
    private String projectName;
    private String college;
    private String leaderName;
    private String competitionName;
    private String transformStage;
}
