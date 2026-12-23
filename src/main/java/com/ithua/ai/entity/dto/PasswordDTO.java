package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 修改密码参数
 *
 * @author wx
 */
@Data
public class PasswordDTO {

    /** 原密码 */
    @NotBlank(message = "原密码不能为空")
    private String oldPassword;

    /** 新密码 */
    @NotBlank(message = "新密码不能为空") @Size(min = 6, max = 32, message = "新密码长度需为 6-32 位")
    private String newPassword;
}
