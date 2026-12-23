package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 项目成果登记参数
 *
 * @author wx
 */
@Data
public class AchievementDTO {

    /** 关联报名ID */
    @NotNull(message = "关联参赛项目不能为空")
    private Long registrationId;

    /** 成果名称 */
    @NotBlank(message = "成果名称不能为空")
    private String name;

    /** 成果类型 */
    @NotBlank(message = "成果类型不能为空")
    private String type;

    /** 取得日期 */
    @NotNull(message = "取得日期不能为空")
    private LocalDate obtainDate;

    /** 署名单位 */
    private String signUnit;

    /** 是否可转化：1-是，0-否 */
    private Integer convertible;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;
}
