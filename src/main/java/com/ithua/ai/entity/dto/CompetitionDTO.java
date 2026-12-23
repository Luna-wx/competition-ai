package com.ithua.ai.entity.dto;

import lombok.Data;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * 竞赛发布/修改参数
 *
 * @author wx
 */
@Data
public class CompetitionDTO {

    /** 竞赛名称 */
    @NotBlank(message = "竞赛名称不能为空") @Size(max = 150, message = "竞赛名称不能超过 150 字")
    private String name;

    /** 竞赛类型 */
    @NotBlank(message = "竞赛类型不能为空")
    private String type;

    /** 赛事级别 */
    @NotBlank(message = "赛事级别不能为空")
    private String level;

    /** 年度 */
    private String year;

    /** 主办单位 */
    private String organizer;

    /** 竞赛开始时间 */
    @NotNull(message = "竞赛开始时间不能为空")
    private LocalDateTime startTime;

    /** 竞赛结束时间 */
    @NotNull(message = "竞赛结束时间不能为空")
    private LocalDateTime endTime;

    /** 报名开始时间 */
    @NotNull(message = "报名开始时间不能为空")
    private LocalDateTime signupStart;

    /** 报名截止时间 */
    @NotNull(message = "报名截止时间不能为空")
    private LocalDateTime signupEnd;

    /** 材料提交截止时间 */
    @NotNull(message = "材料提交截止时间不能为空")
    private LocalDateTime submitDeadline;

    /** 报名名额上限 */
    @NotNull(message = "报名名额上限不能为空") @Min(value = 1, message = "报名名额上限至少为 1")
    private Integer quota;

    /** 参赛要求 */
    private String requirement;

    /** 公假说明 */
    private String leaveNote;

    /** 竞赛简介 */
    private String description;

    /** 赛道配置列表 */
    @Valid
    private List<TrackDTO> tracks;
}
