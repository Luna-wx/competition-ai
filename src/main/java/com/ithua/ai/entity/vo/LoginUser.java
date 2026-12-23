package com.ithua.ai.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 登录会话中的用户信息
 *
 * @author wx
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private String username;
    private String role;
    private String realName;

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
