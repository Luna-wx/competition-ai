package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * 个人信息修改参数
 *
 * @author wx
 */
@Data
public class ProfileDTO {

    /** 姓名 */
    @NotBlank(message = "姓名不能为空")
    private String realName;

    /** 所属学院 */
    private String college;

    /** 学号 */
    private String studentNo;

    /** 手机号 */
    private String phone;

    /** 邮箱 */
    @Email(message = "邮箱格式不正确")
    private String email;
}
