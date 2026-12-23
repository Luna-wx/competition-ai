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
 * 转化跟进记录表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("follow_record")
public class FollowRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 跟踪单ID */
    private Long trackId;

    /** 跟进内容 */
    private String content;

    /** 备注 */
    private String remark;

    /** 跟进人 */
    private String follower;

    /** 跟进时间 */
    private LocalDateTime followTime;

}
