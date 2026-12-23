package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.ScoreAppeal;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 成绩复核视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppealVO extends ScoreAppeal {

    private static final long serialVersionUID = 1L;

    private String registrationCode;
    private String projectName;
    private String applicantName;
    private String competitionName;
}
