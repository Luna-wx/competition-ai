package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.dto.UserSaveDTO;
import com.ithua.ai.entity.query.UserQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.entity.vo.UserVO;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.IUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口（仅管理员）
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/users")
@RequireRole
@RequiredArgsConstructor
public class UserController {

    private final IUserService userService;
    private final IOperationLogService operationLogService;

    /** 分页查询用户 */
    @GetMapping
    public Result<PageResult<UserVO>> page(UserQuery query) {
        return Result.success(userService.pageUsers(query));
    }

    /** 新增用户 */
    @PostMapping
    public Result<UserVO> create(@Valid @RequestBody UserSaveDTO dto) {
        UserVO vo = userService.createUser(dto);
        operationLogService.record("新增用户", "新增账号 " + vo.getUsername() + "（" + vo.getRoleName() + "）");
        return Result.success("用户创建成功，初始密码为：" + (dto.getPassword() == null || dto.getPassword().isBlank() ? "Aa!123" : dto.getPassword()), vo);
    }

    /** 修改用户 */
    @PutMapping("/{id}")
    public Result<UserVO> update(@PathVariable Long id, @Valid @RequestBody UserSaveDTO dto) {
        UserVO vo = userService.updateUser(id, dto);
        operationLogService.record("修改用户", "修改账号 " + vo.getUsername() + " 的信息");
        return Result.success("用户信息已更新", vo);
    }

    /** 删除用户 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.deleteUser(id);
        operationLogService.record("删除用户", "删除用户 ID=" + id);
        return Result.success("用户已删除", null);
    }

    /** 重置密码为默认口令 Aa!123 并解除锁定 */
    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        operationLogService.record("重置密码", "重置用户 ID=" + id + " 的密码为默认口令并解除锁定");
        return Result.success("密码已重置为默认口令 Aa!123，并解除账号锁定", null);
    }

    /** 启用/停用用户 */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.changeStatus(id, status);
        operationLogService.record("修改用户状态", "用户 ID=" + id + " 状态改为 " + (status == 1 ? "正常" : "停用"));
        return Result.success(status == 1 ? "用户已启用" : "用户已停用", null);
    }
}
