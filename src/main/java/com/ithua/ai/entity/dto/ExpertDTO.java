package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * 评审专家新增/修改参数
 *
 * @author wx
 */
@Data
public class ExpertDTO {

    /** 姓名 */
    @NotBlank(message = "专家姓名不能为空")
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
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 状态：可用/回避中/停用 */
    private String status;
}
