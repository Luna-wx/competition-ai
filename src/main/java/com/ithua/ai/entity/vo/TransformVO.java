package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.TransformTrack;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 成果转化跟踪视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TransformVO extends TransformTrack {

    private static final long serialVersionUID = 1L;

    private String achievementName;
    private String achievementType;
    private String projectName;
    private String registrationCode;
    private String college;
    private String competitionName;
}
