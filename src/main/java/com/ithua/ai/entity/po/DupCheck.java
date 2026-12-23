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
 * 查重记录表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("dup_check")
public class DupCheck implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 项目报名ID */
    private Long registrationId;

    /** 所属竞赛 */
    private Long competitionId;

    /** 项目编号 */
    private String projectCode;

    /** 项目名称 */
    private String projectName;

    /** 对标项目ID */
    private Long targetRegistrationId;

    /** 对标项目编号 */
    private String targetCode;

    /** 对标项目名称 */
    private String targetName;

    /** 3-gram Jaccard相似度 */
    private BigDecimal jaccard;

    /** SimHash相似度 */
    private BigDecimal simhash;

    /** 综合相似度 */
    private BigDecimal similarity;

    /** 查重结论 */
    private String conclusion;

    /** 扫描时间 */
    private LocalDateTime scanTime;

}
