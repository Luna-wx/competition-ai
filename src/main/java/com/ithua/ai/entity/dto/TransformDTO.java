package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 成果转化跟踪参数
 *
 * @author wx
 */
@Data
public class TransformDTO {

    /** 关联成果ID */
    @NotNull(message = "关联成果不能为空")
    private Long achievementId;

    /** 对接单位 */
    @NotBlank(message = "对接单位不能为空")
    private String partner;

    /** 转化方式 */
    private String mode;

    /** 合同金额(万元) */
    @DecimalMin(value = "0", message = "合同金额不能为负数")
    private BigDecimal amount;

    /** 跟进人 */
    private String follower;
}
