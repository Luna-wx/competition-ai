package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 转化阶段流转参数
 *
 * @author wx
 */
@Data
public class StageDTO {

    /** 目标阶段 */
    @NotBlank(message = "目标阶段不能为空")
    private String stage;
}
