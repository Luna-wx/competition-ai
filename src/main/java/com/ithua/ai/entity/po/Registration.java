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
 * 竞赛报名（参赛项目）表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("registration")
public class Registration implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 报名编号 */
    private String code;

    /** 所属竞赛 */
    private Long competitionId;

    /** 赛道ID */
    private Long trackId;

    /** 报名学生用户ID */
    private Long userId;

    /** 项目名称 */
    private String projectName;

    /** 团队名称 */
    private String teamName;

    /** 赛道名称 */
    private String track;

    /** 参赛组别 */
    private String groupName;

    /** 所属学院 */
    private String college;

    /** 项目负责人 */
    private String leaderName;

    /** 指导教师 */
    private String advisor;

    /** 团队人数 */
    private Integer teamSize;

    /** 联系电话 */
    private String contactPhone;

    /** 项目简介 */
    private String intro;

    /** 项目阶段 */
    private String stage;

    /** 状态：待审查/审查通过/审查退回/审查不通过/已评审/获奖/未获奖 */
    private String status;

    /** 最终得分 */
    private BigDecimal finalScore;

    /** 获奖等级 */
    private String awardLevel;

    /** 组内名次 */
    private Integer rankNo;

    /** 退回补正次数 */
    private Integer returnCount;

    /** 报名时间 */
    private LocalDateTime signupTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

}
