package com.exam.service.auth.impl;

import com.exam.common.BizException;
import com.exam.common.Constants;
import com.exam.common.ErrorCode;
import com.exam.common.Role;
import com.exam.dto.auth.ChangePasswordRequest;
import com.exam.dto.auth.LoginRequest;
import com.exam.dto.auth.LoginResponse;
import com.exam.dto.auth.RegisterRequest;
import com.exam.entity.SysLoginLog;
import com.exam.entity.SysUser;
import com.exam.mapper.SysLoginLogMapper;
import com.exam.mapper.SysUserMapper;
import com.exam.service.auth.AccountValidator;
import com.exam.service.auth.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 认证服务实现。
 * <p>
 * 注意：登录流程刻意不加 {@code @Transactional}——登录失败也要落库失败次数与日志，
 * 若整体回滚会导致锁定计数失效。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final SysUserMapper sysUserMapper;
    private final SysLoginLogMapper sysLoginLogMapper;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired
    public AuthServiceImpl(SysUserMapper sysUserMapper, SysLoginLogMapper sysLoginLogMapper) {
        this.sysUserMapper = sysUserMapper;
        this.sysLoginLogMapper = sysLoginLogMapper;
    }

    @Override
    public LoginResponse login(LoginRequest request, String ip, String userAgent) {
        String username = request == null || request.getUsername() == null ? null : request.getUsername().trim();
        String password = request == null ? null : request.getPassword();
        String role = request == null || request.getRole() == null ? null : request.getRole().trim();

        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            throw BizException.badRequest("请输入账号与密码");
        }
        if (!Role.isValid(role)) {
            throw BizException.badRequest("请选择登录角色");
        }

        LocalDateTime now = LocalDateTime.now();
        SysUser user = sysUserMapper.selectByUsername(username);

        // 账号不存在：仍需写登录日志
        if (user == null) {
            writeLog(null, username, 0, ip, userAgent);
            throw BizException.badRequest("账号或密码错误");
        }

        // 锁定校验（按账号维度）
        if (user.getLockUntil() != null && user.getLockUntil().isAfter(now)) {
            long remain = remainMinutes(now, user.getLockUntil());
            writeLog(user.getId(), username, 0, ip, userAgent);
            Map<String, Object> data = new HashMap<>();
            data.put("remainMinutes", remain);
            throw new BizException(ErrorCode.TOO_MANY_REQUESTS,
                    "账号已锁定，请 " + remain + " 分钟后再试", data);
        }

        // 停用账号禁止登录
        if (!user.isActive()) {
            writeLog(user.getId(), username, 0, ip, userAgent);
            throw BizException.forbidden("账号已被停用，请联系管理员");
        }

        boolean passwordOk = passwordEncoder.matches(password, user.getPasswordHash());
        boolean roleOk = user.getRole() != null && user.getRole().equalsIgnoreCase(role);

        if (!passwordOk || !roleOk) {
            // 上一次锁定已过期则重新计数
            int base = (user.getLockUntil() != null && !user.getLockUntil().isAfter(now))
                    ? 0 : (user.getFailCount() == null ? 0 : user.getFailCount());
            int failCount = base + 1;
            LocalDateTime lockUntil = null;
            if (failCount >= Constants.LOGIN_FAIL_LIMIT) {
                lockUntil = now.plusMinutes(Constants.LOGIN_LOCK_MINUTES);
            }
            sysUserMapper.updateLoginFail(user.getId(), failCount, lockUntil);
            writeLog(user.getId(), username, 0, ip, userAgent);

            if (lockUntil != null) {
                Map<String, Object> data = new HashMap<>();
                data.put("remainMinutes", (long) Constants.LOGIN_LOCK_MINUTES);
                throw new BizException(ErrorCode.TOO_MANY_REQUESTS,
                        "连续登录失败 " + Constants.LOGIN_FAIL_LIMIT + " 次，账号已锁定 "
                                + Constants.LOGIN_LOCK_MINUTES + " 分钟", data);
            }
            if (passwordOk) {
                throw BizException.badRequest("该账号不属于所选角色，请切换登录入口");
            }
            int remain = Constants.LOGIN_FAIL_LIMIT - failCount;
            throw BizException.badRequest("账号或密码错误，剩余 " + remain + " 次尝试机会");
        }

        // 登录成功：清零失败计数、记录最近登录时间
        sysUserMapper.updateLoginSuccess(user.getId(), now);
        writeLog(user.getId(), username, 1, ip, userAgent);
        log.info("登录成功 userId={} username={} role={} ip={}", user.getId(), username, user.getRole(), ip);

        LoginResponse resp = new LoginResponse();
        resp.setUserId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setRealName(user.getRealName());
        resp.setStudentNo(user.getStudentNo());
        resp.setRole(user.getRole());
        resp.setRedirect(Role.homePath(user.getRole()));
        return resp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写注册信息");
        }
        String studentNo = AccountValidator.requireStudentNo(request.getStudentNo());
        String realName = AccountValidator.requireRealName(request.getRealName());
        String password = AccountValidator.requirePassword(request.getPassword(), "密码");
        AccountValidator.requireConfirm(password, request.getConfirmPassword());

        if (sysUserMapper.countByUsername(studentNo) > 0 || sysUserMapper.countByStudentNo(studentNo) > 0) {
            throw BizException.conflict("该学号已注册，请直接登录");
        }

        SysUser user = new SysUser();
        user.setUsername(studentNo);
        user.setStudentNo(studentNo);
        user.setRealName(realName);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(Role.STUDENT);
        user.setEnabled(1);
        user.setFailCount(0);
        sysUserMapper.insert(user);
        log.info("学生注册成功 userId={} studentNo={}", user.getId(), studentNo);
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写密码信息");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw BizException.unauthorized("账号不存在，请重新登录");
        }
        if (request.getOldPassword() == null || request.getOldPassword().isEmpty()) {
            throw BizException.badRequest("请输入原密码");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw BizException.badRequest("原密码不正确");
        }
        String newPassword = AccountValidator.requirePassword(request.getNewPassword(), "新密码");
        if (request.getConfirmPassword() != null && !request.getConfirmPassword().isEmpty()) {
            AccountValidator.requireConfirm(newPassword, request.getConfirmPassword());
        }
        if (newPassword.equals(request.getOldPassword())) {
            throw BizException.badRequest("新密码不能与原密码相同");
        }
        sysUserMapper.updatePassword(userId, passwordEncoder.encode(newPassword));
        log.info("用户修改密码 userId={}", userId);
    }

    // ================= 内部方法 =================

    private void writeLog(Long userId, String username, int success, String ip, String userAgent) {
        SysLoginLog entity = new SysLoginLog();
        entity.setUserId(userId);
        entity.setUsername(username != null && username.length() > 50 ? username.substring(0, 50) : username);
        entity.setSuccess(success);
        entity.setIp(ip);
        entity.setUserAgent(userAgent);
        sysLoginLogMapper.insert(entity);
    }

    /** 剩余锁定分钟数，向上取整，最小 1 分钟 */
    private long remainMinutes(LocalDateTime now, LocalDateTime lockUntil) {
        long seconds = Duration.between(now, lockUntil).getSeconds();
        return Math.max(1L, (long) Math.ceil(seconds / 60.0));
    }
}
