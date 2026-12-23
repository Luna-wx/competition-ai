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
 * 竞赛赛道配置表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("competition_track")
public class CompetitionTrack implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属竞赛 */
    private Long competitionId;

    /** 赛道名称 */
    private String name;

    /** 参赛组别 */
    private String groupName;

    /** 赛道项目限额 */
    private Integer quota;

    /** 评审要素权重模板 */
    private String weightTemplate;

    /** 状态：启用/停用 */
    private String status;

    /** 创建时间 */
    private LocalDateTime createTime;

}
