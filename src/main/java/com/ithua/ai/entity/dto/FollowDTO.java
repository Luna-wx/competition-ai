package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 转化跟进记录参数
 *
 * @author wx
 */
@Data
public class FollowDTO {

    /** 跟进内容 */
    @NotBlank(message = "跟进内容不能为空") @Size(max = 500, message = "跟进内容不能超过 500 字")
    private String content;

    /** 备注 */
    private String remark;

    /** 跟进人 */
    private String follower;
}
