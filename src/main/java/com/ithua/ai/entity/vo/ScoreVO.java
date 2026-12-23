package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.ReviewScore;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 评审评分单视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ScoreVO extends ReviewScore {

    private static final long serialVersionUID = 1L;

    private String registrationCode;
    private String projectName;
    private String track;
    private String groupName;
    private String expertName;
    private String expertUnit;
    private String competitionName;
}
