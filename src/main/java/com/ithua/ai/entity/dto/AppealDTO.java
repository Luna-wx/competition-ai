package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 成绩复核申请参数
 *
 * @author wx
 */
@Data
public class AppealDTO {

    /** 报名ID */
    @NotNull(message = "报名ID不能为空")
    private Long registrationId;

    /** 复核理由 */
    @NotBlank(message = "复核理由不能为空") @Size(max = 500, message = "复核理由不能超过 500 字")
    private String reason;
}
