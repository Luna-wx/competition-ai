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
 * 成绩合成与排名表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("score_result")
public class ScoreResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 参赛项目 */
    private Long registrationId;

    /** 所属竞赛 */
    private Long competitionId;

    /** 赛道 */
    private String track;

    /** 组别 */
    private String groupName;

    /** 排名分组 */
    private String groupKey;

    /** 评审专家数 */
    private Integer expertCount;

    /** 最低分 */
    private BigDecimal minScore;

    /** 最高分 */
    private BigDecimal maxScore;

    /** 最大分差 */
    private BigDecimal diff;

    /** 是否去极值：1-是，0-否 */
    private Integer removeExtreme;

    /** 最终得分 */
    private BigDecimal finalScore;

    /** 组内名次 */
    private Integer rankNo;

    /** 组内项目总数 */
    private Integer groupTotal;

    /** 获奖等级 */
    private String awardLevel;

    /** 一致性：一致/需复核 */
    private String consistency;

    /** 合成时间 */
    private LocalDateTime calcTime;

}
