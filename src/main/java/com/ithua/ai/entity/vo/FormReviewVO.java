package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.FormReview;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 形式审查视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FormReviewVO extends FormReview {

    private static final long serialVersionUID = 1L;

    private String registrationCode;
    private String projectName;
    private String track;
    private String groupName;
    private String college;
    private String leaderName;
    private String competitionName;
}
