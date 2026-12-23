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
 * 成绩复核申请表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("score_appeal")
public class ScoreAppeal implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 复核单号 */
    private String code;

    /** 参赛项目 */
    private Long registrationId;

    /** 申请人 */
    private Long applicantId;

    /** 复核理由 */
    private String reason;

    /** 状态：待处理/已受理/已驳回 */
    private String status;

    /** 处理意见 */
    private String reply;

    /** 申请时间 */
    private LocalDateTime applyTime;

    /** 处理时间 */
    private LocalDateTime handleTime;

}
