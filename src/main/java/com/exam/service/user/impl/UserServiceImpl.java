package com.exam.service.user.impl;

import com.exam.common.BizException;
import com.exam.common.MsgType;
import com.exam.common.PageResult;
import com.exam.common.Role;
import com.exam.dto.auth.StudentAccountResult;
import com.exam.dto.auth.TeacherCreateRequest;
import com.exam.dto.auth.TeacherVO;
import com.exam.entity.SysConfig;
import com.exam.entity.SysUser;
import com.exam.mapper.SysConfigMapper;
import com.exam.mapper.SysUserMapper;
import com.exam.service.auth.AccountValidator;
import com.exam.service.message.MessageService;
import com.exam.service.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 账号查询与管理服务实现。
 */
@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private static final java.security.SecureRandom PASSWORD_RANDOM = new java.security.SecureRandom();

    private final SysUserMapper sysUserMapper;
    private final SysConfigMapper sysConfigMapper;
    private final MessageService messageService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired
    public UserServiceImpl(SysUserMapper sysUserMapper,
                           SysConfigMapper sysConfigMapper,
                           MessageService messageService) {
        this.sysUserMapper = sysUserMapper;
        this.sysConfigMapper = sysConfigMapper;
        this.messageService = messageService;
    }

    @Override
    public SysUser getById(Long id) {
        return id == null ? null : sysUserMapper.selectById(id);
    }

    @Override
    public SysUser getByUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return sysUserMapper.selectByUsername(username.trim());
    }

    @Override
    public SysUser getByStudentNo(String studentNo) {
        if (studentNo == null || studentNo.isBlank()) {
            return null;
        }
        return sysUserMapper.selectByStudentNo(studentNo.trim());
    }

    @Override
    public boolean existsUsername(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        return sysUserMapper.countByUsername(username.trim()) > 0;
    }

    @Override
    public int countByRole(String role) {
        return sysUserMapper.countByRole(role);
    }

    // ================= 教师管理 =================

    @Override
    public PageResult<TeacherVO> pageTeachers(String keyword, Integer enabled, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size);
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        Integer en = (enabled != null && (enabled == 0 || enabled == 1)) ? enabled : null;

        long total = sysUserMapper.countTeachers(kw, en);
        if (total <= 0) {
            return PageResult.empty(p, s);
        }
        List<SysUser> list = sysUserMapper.selectTeacherPage(kw, en, PageResult.offset(p, s), s);
        List<TeacherVO> vos = new ArrayList<>(list.size());
        for (SysUser u : list) {
            vos.add(toTeacherVO(u));
        }
        return PageResult.of(vos, total, p, s);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TeacherVO createTeacher(TeacherCreateRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写教师信息");
        }
        String username = AccountValidator.requireUsername(request.getUsername());
        String realName = AccountValidator.requireRealName(request.getRealName());
        String password = AccountValidator.requirePassword(request.getPassword(), "初始密码");

        if (sysUserMapper.countByUsername(username) > 0) {
            throw BizException.conflict("工号已存在，请更换");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setRealName(realName);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(Role.TEACHER);
        user.setEnabled(1);
        user.setFailCount(0);
        sysUserMapper.insert(user);
        log.info("管理员新增教师 userId={} username={}", user.getId(), username);
        return toTeacherVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TeacherVO toggleTeacher(Long teacherId, Integer enabled) {
        SysUser user = requireTeacher(teacherId);
        int target;
        if (enabled != null && (enabled == 0 || enabled == 1)) {
            target = enabled;
        } else {
            target = user.isActive() ? 0 : 1;
        }
        sysUserMapper.updateEnabled(user.getId(), target);
        user.setEnabled(target);
        log.info("管理员{}教师 userId={}", target == 1 ? "启用" : "停用", user.getId());
        return toTeacherVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String resetTeacherPassword(Long adminId, Long teacherId) {
        SysUser user = requireTeacher(teacherId);
        byte[] random = new byte[18];
        PASSWORD_RANDOM.nextBytes(random);
        String plain = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        sysUserMapper.updatePassword(user.getId(), passwordEncoder.encode(plain));
        // 系统通知（docs/01 4.5：管理员操作 → 被操作人）
        messageService.sendToUser(adminId, user.getId(), MsgType.SYSTEM,
                "密码已重置",
                "管理员已重置您的密码，请通过私密渠道联系管理员领取临时密码。",
                null);
        log.info("管理员重置教师密码 userId={}", user.getId());
        return plain;
    }

    // ================= 学生账号 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudentAccountResult findOrCreateStudent(String studentNo, String realName) {
        String no = AccountValidator.requireStudentNo(studentNo);
        AccountValidator.requireRealName(realName);
        SysUser exists = sysUserMapper.selectByStudentNo(no);
        if (exists == null) {
            throw BizException.badRequest("请让学生先自行注册账号");
        }
        return StudentAccountResult.of(exists.getId(), false, null);
    }

    @Override
    public List<SysUser> listByStudentNos(Collection<String> studentNos) {
        if (studentNos == null || studentNos.isEmpty()) {
            return List.of();
        }
        return sysUserMapper.selectByStudentNos(studentNos);
    }

    // ================= 内部方法 =================

    private SysUser requireTeacher(Long teacherId) {
        if (teacherId == null) {
            throw BizException.badRequest("教师 ID 不能为空");
        }
        SysUser user = sysUserMapper.selectById(teacherId);
        if (user == null || !Role.TEACHER.equalsIgnoreCase(user.getRole())) {
            throw BizException.notFound("教师账号不存在");
        }
        return user;
    }

    private TeacherVO toTeacherVO(SysUser u) {
        TeacherVO vo = new TeacherVO();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setRealName(u.getRealName());
        vo.setEnabled(u.getEnabled());
        vo.setLastLoginAt(u.getLastLoginAt());
        vo.setCreatedAt(u.getCreatedAt());
        return vo;
    }

}
