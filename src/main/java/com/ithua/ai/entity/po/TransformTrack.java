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
 * 成果转化跟踪表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("transform_track")
public class TransformTrack implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 跟踪单号 */
    private String code;

    /** 关联成果 */
    private Long achievementId;

    /** 对接单位 */
    private String partner;

    /** 转化方式 */
    private String mode;

    /** 合同金额(万元) */
    private BigDecimal amount;

    /** 转化阶段 */
    private String stage;

    /** 跟进次数 */
    private Integer followCount;

    /** 最近跟进时间 */
    private LocalDateTime lastFollow;

    /** 跟进人 */
    private String follower;

    /** 建立时间 */
    private LocalDateTime createTime;

}
