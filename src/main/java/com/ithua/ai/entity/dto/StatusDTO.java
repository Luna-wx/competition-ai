package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 状态流转参数
 *
 * @author wx
 */
@Data
public class StatusDTO {

    /** 目标状态 */
    @NotBlank(message = "目标状态不能为空")
    private String status;
}
