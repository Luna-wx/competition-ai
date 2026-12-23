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
 * 系统用户表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("sys_user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 登录账号 */
    private String username;

    /** 口令摘要 */
    private String password;

    /** 口令盐值 */
    private String salt;

    /** 姓名 */
    private String realName;

    /** 角色：ADMIN-管理员，STUDENT-学生 */
    private String role;

    /** 所属学院 */
    private String college;

    /** 学号 */
    private String studentNo;

    /** 手机 */
    private String phone;

    /** 邮箱 */
    private String email;

    /** 状态：1-正常，0-停用 */
    private Integer status;

    /** 连续登录失败次数 */
    private Integer failCount;

    /** 锁定截止时间 */
    private LocalDateTime lockUntil;

    /** 最近登录时间 */
    private LocalDateTime lastLogin;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

}
