package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.LoginDTO;
import com.ithua.ai.entity.dto.PasswordDTO;
import com.ithua.ai.entity.dto.ProfileDTO;
import com.ithua.ai.entity.dto.RegisterDTO;
import com.ithua.ai.entity.dto.UserSaveDTO;
import com.ithua.ai.entity.po.User;
import com.ithua.ai.entity.query.UserQuery;
import com.ithua.ai.entity.vo.LoginVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.UserVO;

/**
 * <p>
 * 系统用户表 服务类：登录认证、个人信息与用户管理
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IUserService extends IService<User> {

    /** 登录：校验口令、失败锁定并签发会话令牌 */
    LoginVO login(LoginDTO dto);

    /** 学生自助注册 */
    UserVO register(RegisterDTO dto);

    /** 当前登录用户信息 */
    UserVO currentUser();

    /** 修改个人信息 */
    UserVO updateProfile(ProfileDTO dto);

    /** 修改登录密码 */
    void changePassword(PasswordDTO dto);

    /** 管理员分页查询用户 */
    PageResult<UserVO> pageUsers(UserQuery query);

    /** 管理员新增用户 */
    UserVO createUser(UserSaveDTO dto);

    /** 管理员修改用户 */
    UserVO updateUser(Long id, UserSaveDTO dto);

    /** 管理员删除用户 */
    void deleteUser(Long id);

    /** 管理员重置用户密码为默认口令并解锁 */
    void resetPassword(Long id);

    /** 管理员启用/停用用户 */
    void changeStatus(Long id, Integer status);
}
