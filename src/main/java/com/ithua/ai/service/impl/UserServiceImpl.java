package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.LoginDTO;
import com.ithua.ai.entity.dto.PasswordDTO;
import com.ithua.ai.entity.dto.ProfileDTO;
import com.ithua.ai.entity.dto.RegisterDTO;
import com.ithua.ai.entity.dto.UserSaveDTO;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.User;
import com.ithua.ai.entity.query.UserQuery;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.LoginVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.UserVO;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.UserMapper;
import com.ithua.ai.service.IRegistrationService;
import com.ithua.ai.service.IUserService;
import com.ithua.ai.util.PasswordUtil;
import com.ithua.ai.util.SessionManager;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * <p>
 * 系统用户表 服务实现类
 * </p>
 * 口令安全策略：
 * 1. 数据库只保存加盐摘要 SHA-256(salt + ":" + 明文口令)，不保存明文；
 * 2. 连续 5 次口令错误锁定账号 15 分钟，登录成功后清零计数；
 * 3. 登录成功后签发随机会话令牌，由拦截器统一校验。
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    /** 默认初始口令 */
    private static final String DEFAULT_PASSWORD = "Aa!123";
    /** 允许的最大连续登录失败次数 */
    private static final int MAX_FAIL_COUNT = 5;
    /** 锁定时长（分钟） */
    private static final int LOCK_MINUTES = 15;
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{3,20}$");

    private final SessionManager sessionManager;
    private final IRegistrationService registrationService;

    @Override
    public LoginVO login(LoginDTO dto) {
        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        User user = lambdaQuery().eq(User::getUsername, username).one();
        if (user == null) {
            throw new BusinessException("账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已停用，请联系管理员");
        }
        LocalDateTime now = LocalDateTime.now();
        if (user.getLockUntil() != null && user.getLockUntil().isAfter(now)) {
            long minutes = Math.max(1, Duration.between(now, user.getLockUntil()).toMinutes() + 1);
            throw new BusinessException("账号已被锁定，请 " + minutes + " 分钟后再试");
        }
        // 登录口令使用加盐摘要比对，避免明文存储
        if (!PasswordUtil.matches(dto.getPassword(), user.getSalt(), user.getPassword())) {
            int fails = (user.getFailCount() == null ? 0 : user.getFailCount()) + 1;
            if (fails >= MAX_FAIL_COUNT) {
                lambdaUpdate().eq(User::getId, user.getId())
                        .set(User::getFailCount, 0)
                        .set(User::getLockUntil, now.plusMinutes(LOCK_MINUTES))
                        .update();
                throw new BusinessException("密码连续错误 " + MAX_FAIL_COUNT + " 次，账号已锁定 " + LOCK_MINUTES + " 分钟");
            }
            lambdaUpdate().eq(User::getId, user.getId())
                    .set(User::getFailCount, fails)
                    .set(User::getLockUntil, null)
                    .update();
            throw new BusinessException("账号或密码错误，还可尝试 " + (MAX_FAIL_COUNT - fails) + " 次");
        }
        // 登录成功：清空失败计数与锁定时间，记录最近登录时间
        lambdaUpdate().eq(User::getId, user.getId())
                .set(User::getFailCount, 0)
                .set(User::getLockUntil, null)
                .set(User::getLastLogin, now)
                .update();
        user.setFailCount(0).setLockUntil(null).setLastLogin(now);
        String token = sessionManager.create(new LoginUser(user.getId(), user.getUsername(), user.getRole(), user.getRealName()));
        return new LoginVO(token, UserVO.from(user));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(RegisterDTO dto) {
        String username = dto.getUsername().trim();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException("登录账号只能由 3-20 位字母、数字或下划线组成");
        }
        if (lambdaQuery().eq(User::getUsername, username).count() > 0) {
            throw new BusinessException("登录账号已存在，请更换");
        }
        if (dto.getPassword() == null || !dto.getPassword().matches("\\S{6,32}")) {
            throw new BusinessException("登录密码需为 6-32 位且不能包含空格");
        }
        String salt = PasswordUtil.randomSalt();
        LocalDateTime now = LocalDateTime.now();
        User user = new User()
                .setUsername(username)
                .setSalt(salt)
                .setPassword(PasswordUtil.hash(dto.getPassword(), salt))
                .setRealName(dto.getRealName().trim())
                .setRole(BusinessConstants.ROLE_STUDENT)
                .setCollege(dto.getCollege())
                .setStudentNo(dto.getStudentNo())
                .setPhone(dto.getPhone())
                .setEmail(dto.getEmail())
                .setStatus(1)
                .setFailCount(0)
                .setCreateTime(now)
                .setUpdateTime(now);
        save(user);
        return UserVO.from(user);
    }

    @Override
    public UserVO currentUser() {
        Long userId = UserContext.userId();
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(401, "登录用户不存在，请重新登录");
        }
        return UserVO.from(user);
    }

    @Override
    public UserVO updateProfile(ProfileDTO dto) {
        Long userId = UserContext.userId();
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(401, "登录用户不存在，请重新登录");
        }
        user.setRealName(dto.getRealName().trim())
                .setCollege(dto.getCollege())
                .setStudentNo(dto.getStudentNo())
                .setPhone(dto.getPhone())
                .setEmail(dto.getEmail())
                .setUpdateTime(LocalDateTime.now());
        updateById(user);
        // 同步刷新会话中的展示信息（侧边栏姓名等）
        sessionManager.refreshUser(userId,
                new LoginUser(user.getId(), user.getUsername(), user.getRole(), user.getRealName()));
        return UserVO.from(user);
    }

    @Override
    public void changePassword(PasswordDTO dto) {
        if (!dto.getNewPassword().matches("\\S{6,32}")) {
            throw new BusinessException("新密码需为 6-32 位且不能包含空格");
        }
        if (dto.getOldPassword().equals(dto.getNewPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        Long userId = UserContext.userId();
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(401, "登录用户不存在，请重新登录");
        }
        if (!PasswordUtil.matches(dto.getOldPassword(), user.getSalt(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        String salt = PasswordUtil.randomSalt();
        User update = new User().setId(userId)
                .setSalt(salt)
                .setPassword(PasswordUtil.hash(dto.getNewPassword(), salt))
                .setUpdateTime(LocalDateTime.now());
        updateById(update);
    }

    @Override
    public PageResult<UserVO> pageUsers(UserQuery query) {
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        Page<User> page = lambdaQuery()
                .and(notBlank(query.getKeyword()), w -> w.like(User::getUsername, query.getKeyword())
                        .or().like(User::getRealName, query.getKeyword())
                        .or().like(User::getStudentNo, query.getKeyword()))
                .eq(notBlank(query.getRole()), User::getRole, query.getRole())
                .eq(query.getStatus() != null, User::getStatus, query.getStatus())
                .eq(notBlank(query.getCollege()), User::getCollege, query.getCollege())
                .orderByDesc(User::getId)
                .page(new Page<>(current, size));
        List<UserVO> records = page.getRecords().stream().map(UserVO::from).toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO createUser(UserSaveDTO dto) {
        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException("登录账号只能由 3-20 位字母、数字或下划线组成");
        }
        if (lambdaQuery().eq(User::getUsername, username).count() > 0) {
            throw new BusinessException("登录账号已存在，请更换");
        }
        String rawPassword = dto.getPassword() == null || dto.getPassword().isBlank() ? DEFAULT_PASSWORD : dto.getPassword();
        if (!rawPassword.matches("\\S{6,32}")) {
            throw new BusinessException("初始密码需为 6-32 位且不能包含空格");
        }
        String role = checkRole(dto.getRole());
        String salt = PasswordUtil.randomSalt();
        LocalDateTime now = LocalDateTime.now();
        User user = new User()
                .setUsername(username)
                .setSalt(salt)
                .setPassword(PasswordUtil.hash(rawPassword, salt))
                .setRealName(dto.getRealName().trim())
                .setRole(role)
                .setCollege(dto.getCollege())
                .setStudentNo(dto.getStudentNo())
                .setPhone(dto.getPhone())
                .setEmail(dto.getEmail())
                .setStatus(dto.getStatus() == null ? 1 : dto.getStatus())
                .setFailCount(0)
                .setCreateTime(now)
                .setUpdateTime(now);
        save(user);
        return UserVO.from(user);
    }

    @Override
    public UserVO updateUser(Long id, UserSaveDTO dto) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setRealName(dto.getRealName().trim())
                .setRole(checkRole(dto.getRole()))
                .setCollege(dto.getCollege())
                .setStudentNo(dto.getStudentNo())
                .setPhone(dto.getPhone())
                .setEmail(dto.getEmail())
                .setStatus(dto.getStatus() == null ? user.getStatus() : dto.getStatus())
                .setUpdateTime(LocalDateTime.now());
        updateById(user);
        sessionManager.refreshUser(id, new LoginUser(user.getId(), user.getUsername(), user.getRole(), user.getRealName()));
        return UserVO.from(user);
    }

    @Override
    public void deleteUser(Long id) {
        if (id.equals(UserContext.userId())) {
            throw new BusinessException("不能删除当前登录账号");
        }
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        long regCount = registrationService.lambdaQuery().eq(Registration::getUserId, id).count();
        if (regCount > 0) {
            throw new BusinessException("该用户已有报名参赛记录，不能删除，可改为停用");
        }
        removeById(id);
    }

    @Override
    public void resetPassword(Long id) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        String salt = PasswordUtil.randomSalt();
        lambdaUpdate().eq(User::getId, id)
                .set(User::getSalt, salt)
                .set(User::getPassword, PasswordUtil.hash(DEFAULT_PASSWORD, salt))
                .set(User::getFailCount, 0)
                .set(User::getLockUntil, null)
                .set(User::getUpdateTime, LocalDateTime.now())
                .update();
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        if (id.equals(UserContext.userId())) {
            throw new BusinessException("不能停用当前登录账号");
        }
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("用户状态只能为 1（正常）或 0（停用）");
        }
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        updateById(new User().setId(id).setStatus(status).setUpdateTime(LocalDateTime.now()));
    }

    private String checkRole(String role) {
        if (role == null || role.isBlank()) {
            return BusinessConstants.ROLE_STUDENT;
        }
        if (!BusinessConstants.ROLE_ADMIN.equals(role) && !BusinessConstants.ROLE_STUDENT.equals(role)) {
            throw new BusinessException("角色只能为 ADMIN（管理员）或 STUDENT（学生）");
        }
        return role;
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
