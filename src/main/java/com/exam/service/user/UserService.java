package com.exam.service.user;

import com.exam.common.PageResult;
import com.exam.dto.auth.StudentAccountResult;
import com.exam.dto.auth.TeacherCreateRequest;
import com.exam.dto.auth.TeacherVO;
import com.exam.entity.SysUser;

import java.util.Collection;
import java.util.List;

/**
 * 账号查询与管理服务（教师 / 学生）。
 */
public interface UserService {

    SysUser getById(Long id);

    SysUser getByUsername(String username);

    /** 学号查询学生账号 */
    SysUser getByStudentNo(String studentNo);

    /** 登录名是否已被占用 */
    boolean existsUsername(String username);

    /** 按角色统计账号数（管理员概览） */
    int countByRole(String role);

    // ================= 教师管理（管理员端） =================

    PageResult<TeacherVO> pageTeachers(String keyword, Integer enabled, Integer page, Integer size);

    TeacherVO createTeacher(TeacherCreateRequest request);

    /** 启用 / 停用教师；enabled 为 null 时取反当前状态 */
    TeacherVO toggleTeacher(Long teacherId, Integer enabled);

    /** 重置教师密码为初始值，返回重置后的明文密码。adminId 为操作管理员，用于发送系统通知 */
    String resetTeacherPassword(Long adminId, Long teacherId);

    // ================= 学生账号（批量导入用） =================

    /** 查找已经注册的学生账号；公开版不隐式创建账号。 */
    StudentAccountResult findOrCreateStudent(String studentNo, String realName);

    /** 批量查询已注册学生 */
    List<SysUser> listByStudentNos(Collection<String> studentNos);
}
