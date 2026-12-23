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
 * 评审指派表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("review_assign")
public class ReviewAssign implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 指派单号 */
    private String code;

    /** 参赛项目 */
    private Long registrationId;

    /** 所属竞赛 */
    private Long competitionId;

    /** 评审专家 */
    private Long expertId;

    /** 状态：已指派/已接受/已提交/已退回 */
    private String status;

    /** 回避事由 */
    private String avoidReason;

    /** 领域匹配度 */
    private Integer matchScore;

    /** 指派时间 */
    private LocalDateTime assignTime;

    /** 接受时间 */
    private LocalDateTime acceptTime;

    /** 提交时间 */
    private LocalDateTime submitTime;

}
