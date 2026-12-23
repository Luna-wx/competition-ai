package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 竞赛通知润色参数
 *
 * @author wx
 */
@Data
public class PolishDTO {

    /** 通知草稿 */
    @NotBlank(message = "通知草稿内容不能为空") @Size(max = 4000, message = "通知草稿不能超过 4000 字")
    private String content;

    /** 关联竞赛名称 */
    private String competitionName;
}
