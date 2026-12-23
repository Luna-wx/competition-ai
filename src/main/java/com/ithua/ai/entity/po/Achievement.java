package com.ithua.ai.entity.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 项目成果表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("achievement")
public class Achievement implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 成果编号 */
    private String code;

    /** 关联参赛项目 */
    private Long registrationId;

    /** 成果名称 */
    private String name;

    /** 成果类型 */
    private String type;

    /** 取得日期 */
    private LocalDate obtainDate;

    /** 署名单位 */
    private String signUnit;

    /** 是否可转化：1-是，0-否 */
    private Integer convertible;

    /** 状态：已登记/已核验/已作废 */
    private String status;

    /** 备注 */
    private String remark;

    /** 登记时间 */
    private LocalDateTime createTime;

}
