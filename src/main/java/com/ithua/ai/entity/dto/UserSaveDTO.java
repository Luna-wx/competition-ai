package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * 管理员新增/修改用户参数
 *
 * @author wx
 */
@Data
public class UserSaveDTO {

    /** 登录账号 */
    private String username;

    /** 初始密码（新增时必填） */
    private String password;

    /** 姓名 */
    @NotBlank(message = "姓名不能为空")
    private String realName;

    /** 角色：ADMIN/STUDENT */
    private String role;

    /** 所属学院 */
    private String college;

    /** 学号 */
    private String studentNo;

    /** 手机号 */
    private String phone;

    /** 邮箱 */
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 状态：1-正常，0-停用 */
    private Integer status;
}
