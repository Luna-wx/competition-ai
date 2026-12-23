package com.ithua.ai.entity.dto;

import lombok.Data;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 专家指派参数
 *
 * @author wx
 */
@Data
public class AssignDTO {

    /** 参赛项目ID */
    @NotNull(message = "报名ID不能为空")
    private Long registrationId;

    /** 指派专家人数 */
    @Min(value = 1, message = "指派人数至少为 1") @Max(value = 5, message = "单个项目最多指派 5 位专家")
    private Integer count;

    /** 指定专家ID列表（可选，不传则按工作量均衡自动指派） */
    private List<Long> expertIds;
}
