package com.ithua.ai.entity.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 竞赛信息表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("competition")
public class Competition implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 竞赛编号 */
    private String code;

    /** 竞赛名称 */
    private String name;

    /** 竞赛类型 */
    private String type;

    /** 赛事级别 */
    private String level;

    /** 年度 */
    private String year;

    /** 主办单位 */
    private String organizer;

    /** 竞赛开始时间 */
    private LocalDateTime startTime;

    /** 竞赛结束时间 */
    private LocalDateTime endTime;

    /** 报名开始时间 */
    private LocalDateTime signupStart;

    /** 报名截止时间 */
    private LocalDateTime signupEnd;

    /** 材料提交截止时间 */
    private LocalDateTime submitDeadline;

    /** 报名名额上限 */
    private Integer quota;

    /** 已报名人数 */
    private Integer registeredCount;

    /** 参赛要求 */
    private String requirement;

    /** 公假说明 */
    private String leaveNote;

    /** 竞赛简介 */
    private String description;

    /** 状态：筹备中/报名中/已满/评审中/已公示/已结束 */
    private String status;

    /** 发布人 */
    private Long createBy;

    /** 发布时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

}
