package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * 竞赛赛道配置参数
 *
 * @author wx
 */
@Data
public class TrackDTO {

    /** 赛道ID（修改时传） */
    private Long id;

    /** 赛道名称 */
    @NotBlank(message = "赛道名称不能为空")
    private String name;

    /** 参赛组别 */
    @NotBlank(message = "参赛组别不能为空")
    private String groupName;

    /** 赛道项目限额 */
    @Min(value = 1, message = "赛道限额至少为 1")
    private Integer quota;

    /** 评审要素权重模板 */
    private String weightTemplate;

    /** 状态：启用/停用 */
    private String status;
}
