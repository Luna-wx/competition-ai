package com.ithua.ai.controller;

import com.ithua.ai.entity.dto.LoginDTO;
import com.ithua.ai.entity.dto.PasswordDTO;
import com.ithua.ai.entity.dto.ProfileDTO;
import com.ithua.ai.entity.dto.RegisterDTO;
import com.ithua.ai.entity.vo.LoginVO;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.entity.vo.UserVO;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.IUserService;
import com.ithua.ai.util.SessionManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证与个人信息接口
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final IUserService userService;
    private final SessionManager sessionManager;
    private final IOperationLogService operationLogService;

    /** 登录：返回会话令牌与用户信息 */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        LoginVO vo = userService.login(dto);
        return Result.success("登录成功", vo);
    }

    /** 学生自助注册 */
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.success("注册成功，请使用新账号登录", userService.register(dto));
    }

    /** 退出登录：销毁会话令牌 */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7).trim() : request.getParameter("token");
        sessionManager.remove(token);
        operationLogService.record("退出登录", "用户退出系统");
        return Result.success("已退出登录", null);
    }

    /** 当前登录用户信息 */
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.success(userService.currentUser());
    }

    /** 修改个人信息 */
    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@Valid @RequestBody ProfileDTO dto) {
        UserVO vo = userService.updateProfile(dto);
        operationLogService.record("修改个人信息", "更新个人资料：" + vo.getRealName());
        return Result.success("个人信息已更新", vo);
    }

    /** 修改登录密码 */
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordDTO dto) {
        userService.changePassword(dto);
        operationLogService.record("修改密码", "用户修改登录密码");
        return Result.success("密码修改成功，请妥善保管新密码", null);
    }
}
