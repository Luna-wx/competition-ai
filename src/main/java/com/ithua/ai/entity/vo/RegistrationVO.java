package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.Registration;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 报名（参赛项目）视图对象
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RegistrationVO extends Registration {

    private static final long serialVersionUID = 1L;

    private String competitionName;
    private String competitionType;
    private String competitionLevel;
    private String competitionStatus;
    private String userUsername;
    private Integer materialCount;
    private List<String> materialTypes;
    private String formConclusion;
    private String formOpinion;
    private Boolean canModify;
    private Integer teamMemberCount;
    private Boolean hasResult;
}
