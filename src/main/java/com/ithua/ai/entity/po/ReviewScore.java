package com.ithua.ai.entity.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * 评审评分单表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("review_score")
public class ReviewScore implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 评分单号 */
    private String code;

    /** 指派单ID */
    private Long assignId;

    /** 参赛项目 */
    private Long registrationId;

    /** 所属竞赛 */
    private Long competitionId;

    /** 评审专家 */
    private Long expertId;

    /** 项目创新性(权重25%) */
    private BigDecimal innovation;

    /** 商业价值与可行性(权重20%) */
    private BigDecimal commercial;

    /** 团队协作与执行力(权重15%) */
    private BigDecimal team;

    /** 社会价值与带动就业(权重20%) */
    private BigDecimal social;

    /** 现场表达与答辩(权重20%) */
    private BigDecimal presentation;

    /** 加权总分 */
    private BigDecimal total;

    /** 评语 */
    private String comment;

    /** 状态：草稿/已提交 */
    private String status;

    /** 打分时间 */
    private LocalDateTime scoreTime;

}
