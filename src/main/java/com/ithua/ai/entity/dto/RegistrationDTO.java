package com.ithua.ai.entity.dto;

import lombok.Data;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 竞赛报名/项目修改参数
 *
 * @author wx
 */
@Data
public class RegistrationDTO {

    /** 所属竞赛 */
    @NotNull(message = "请选择要报名的竞赛")
    private Long competitionId;

    /** 赛道ID */
    private Long trackId;

    /** 项目名称 */
    @NotBlank(message = "项目名称不能为空")
    private String projectName;

    /** 团队名称 */
    private String teamName;

    /** 赛道名称 */
    private String track;

    /** 参赛组别 */
    private String groupName;

    /** 所属学院 */
    private String college;

    /** 项目负责人 */
    @NotBlank(message = "项目负责人不能为空")
    private String leaderName;

    /** 指导教师 */
    private String advisor;

    /** 团队人数 */
    @NotNull(message = "团队人数不能为空")
    private Integer teamSize;

    /** 联系电话 */
    private String contactPhone;

    /** 项目简介 */
    @NotBlank(message = "项目简介不能为空")
    private String intro;

    /** 项目阶段 */
    private String stage;

    /** 团队成员列表 */
    @Valid
    private List<MemberDTO> members;
}
