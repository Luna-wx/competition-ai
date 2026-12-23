package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求参数
 *
 * @author wx
 */
@Data
public class LoginDTO {

    /** 登录账号 */
    @NotBlank(message = "登录账号不能为空")
    private String username;

    /** 登录密码 */
    @NotBlank(message = "登录密码不能为空")
    private String password;
}
