package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 形式审查人工结论参数
 *
 * @author wx
 */
@Data
public class ReviewDTO {

    /** 报名ID */
    @NotNull(message = "报名ID不能为空")
    private Long registrationId;

    /** 审查结论：通过/退回补正/不通过 */
    @NotBlank(message = "审查结论不能为空")
    private String conclusion;

    /** 审查意见 */
    private String opinion;
}
