package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 路演提示词辅助参数
 *
 * @author wx
 */
@Data
public class RoadshowDTO {

    /** 项目名称 */
    @NotBlank(message = "项目名称不能为空")
    private String projectName;

    /** 项目简介 */
    @NotBlank(message = "项目简介不能为空")
    private String intro;

    /** 竞赛名称 */
    private String competitionName;

    /** 项目阶段 */
    private String stage;
}
