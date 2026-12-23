package com.ithua.ai.entity.vo;

import com.ithua.ai.entity.po.User;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户视图对象（隐藏口令与盐值）
 *
 * @author wx
 */
@Data
public class UserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String username;
    private String realName;
    private String role;
    private String roleName;
    private String college;
    private String studentNo;
    private String phone;
    private String email;
    private Integer status;
    private Integer failCount;
    private LocalDateTime lockUntil;
    private LocalDateTime lastLogin;
    private LocalDateTime createTime;

    public static UserVO from(User user) {
        if (user == null) {
            return null;
        }
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setRoleName("ADMIN".equals(user.getRole()) ? "管理员" : "学生");
        vo.setCollege(user.getCollege());
        vo.setStudentNo(user.getStudentNo());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setStatus(user.getStatus());
        vo.setFailCount(user.getFailCount());
        vo.setLockUntil(user.getLockUntil());
        vo.setLastLogin(user.getLastLogin());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
