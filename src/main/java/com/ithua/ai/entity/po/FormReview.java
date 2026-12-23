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
 * 材料形式审查单表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("form_review")
public class FormReview implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 审查单号 */
    private String reviewNo;

    /** 所属报名 */
    private Long registrationId;

    /** 所属竞赛 */
    private Long competitionId;

    /** 审查人 */
    private Long reviewerId;

    /** 审查结论：通过/退回补正/不通过 */
    private String conclusion;

    /** 缺交项数 */
    private Integer missingCount;

    /** 不合格项数 */
    private Integer invalidCount;

    /** 累计退回次数 */
    private Integer returnCount;

    /** 最高查重相似度 */
    private BigDecimal dupSimilarity;

    /** 最高相似项目 */
    private String dupTargetName;

    /** 查重结论 */
    private String dupConclusion;

    /** 规则校验提示 */
    private String ruleTips;

    /** 审查意见 */
    private String opinion;

    /** 审查时间 */
    private LocalDateTime reviewTime;

}
