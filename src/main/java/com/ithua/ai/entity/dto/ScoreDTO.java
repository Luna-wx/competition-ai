package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 评审评分提交参数
 *
 * @author wx
 */
@Data
public class ScoreDTO {

    /** 指派单ID */
    @NotNull(message = "指派单ID不能为空")
    private Long assignId;

    /** 项目创新性(25%) */
    @NotNull(message = "项目创新性评分不能为空") @DecimalMin(value = "0", message = "项目创新性评分不能低于 0 分") @DecimalMax(value = "100", message = "项目创新性评分不能高于 100 分")
    private BigDecimal innovation;

    /** 商业价值与可行性(20%) */
    @NotNull(message = "商业价值与可行性评分不能为空") @DecimalMin(value = "0", message = "商业价值评分不能低于 0 分") @DecimalMax(value = "100", message = "商业价值评分不能高于 100 分")
    private BigDecimal commercial;

    /** 团队协作与执行力(15%) */
    @NotNull(message = "团队协作与执行力评分不能为空") @DecimalMin(value = "0", message = "团队协作评分不能低于 0 分") @DecimalMax(value = "100", message = "团队协作评分不能高于 100 分")
    private BigDecimal team;

    /** 社会价值与带动就业(20%) */
    @NotNull(message = "社会价值与带动就业评分不能为空") @DecimalMin(value = "0", message = "社会价值评分不能低于 0 分") @DecimalMax(value = "100", message = "社会价值评分不能高于 100 分")
    private BigDecimal social;

    /** 现场表达与答辩(20%) */
    @NotNull(message = "现场表达与答辩评分不能为空") @DecimalMin(value = "0", message = "现场表达评分不能低于 0 分") @DecimalMax(value = "100", message = "现场表达评分不能高于 100 分")
    private BigDecimal presentation;

    /** 评语 */
    @Size(max = 500, message = "评语不能超过 500 字")
    private String comment;
}
