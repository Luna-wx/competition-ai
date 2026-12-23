package com.ithua.ai.entity.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 团队成员参数
 *
 * @author wx
 */
@Data
public class MemberDTO {

    /** 姓名 */
    @NotBlank(message = "成员姓名不能为空")
    private String name;

    /** 学号 */
    private String studentNo;

    /** 团队角色 */
    private String role;

    /** 分工说明 */
    private String duty;
}
