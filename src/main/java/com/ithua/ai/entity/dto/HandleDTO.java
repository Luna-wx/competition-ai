package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 复核处理参数
 *
 * @author wx
 */
@Data
public class HandleDTO {

    /** 处理结果：已受理/已驳回 */
    @NotBlank(message = "处理结果不能为空")
    private String status;

    /** 处理意见 */
    @NotBlank(message = "处理意见不能为空") @Size(max = 500, message = "处理意见不能超过 500 字")
    private String reply;
}
