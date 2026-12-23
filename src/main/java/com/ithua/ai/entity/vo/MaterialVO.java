package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.Material;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 参赛材料视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialVO extends Material {

    private static final long serialVersionUID = 1L;

    private String registrationCode;
    private String projectName;
    private String competitionName;
    private String studentName;
    private String materialTypeName;
    /** 当前是否允许修改（仅本人、截止时间前） */
    private Boolean canModify;
    private String submitDeadlineText;
}
