package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 学生注册请求参数
 *
 * @author wx
 */
@Data
public class RegisterDTO {

    /** 登录账号 */
    @NotBlank(message = "登录账号不能为空") @Size(min = 3, max = 20, message = "登录账号长度需为 3-20 位")
    private String username;

    /** 登录密码 */
    @NotBlank(message = "登录密码不能为空") @Size(min = 6, max = 32, message = "登录密码长度需为 6-32 位")
    @Pattern(regexp = "\\S{6,32}", message = "登录密码需为 6-32 位且不能包含空格")
    private String password;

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
