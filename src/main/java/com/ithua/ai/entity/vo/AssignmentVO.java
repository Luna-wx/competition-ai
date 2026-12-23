package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.ReviewAssign;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 评审指派视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AssignmentVO extends ReviewAssign {

    private static final long serialVersionUID = 1L;

    private String registrationCode;
    private String projectName;
    private String track;
    private String groupName;
    private String competitionName;
    private String expertName;
    private String expertUnit;
    private String expertTitle;
    private String expertField;
    private Boolean scored;
}
