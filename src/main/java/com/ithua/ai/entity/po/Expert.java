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
 * 评审专家表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("expert")
public class Expert implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 专家编号 */
    private String code;

    /** 姓名 */
    private String name;

    /** 所属单位 */
    private String unit;

    /** 职称 */
    private String title;

    /** 专业领域 */
    private String field;

    /** 评审届次 */
    private Integer sessions;

    /** 手机 */
    private String phone;

    /** 邮箱 */
    private String email;

    /** 已指派项目数 */
    private Integer assignCount;

    /** 状态：可用/回避中/停用 */
    private String status;

    /** 入库时间 */
    private LocalDateTime createTime;

}
