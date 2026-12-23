package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.ScoreResult;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 成绩合成排名视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ResultVO extends ScoreResult {

    private static final long serialVersionUID = 1L;

    private String registrationCode;
    private String projectName;
    private String college;
    private String leaderName;
    private String competitionName;
}
