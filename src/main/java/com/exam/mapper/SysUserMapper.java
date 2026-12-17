package com.exam.mapper;

import com.exam.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 账号表 Mapper（M1 归属）。
 */
public interface SysUserMapper {

    SysUser selectById(@Param("id") Long id);

    int countEnabledByIdAndRole(@Param("id") Long id, @Param("role") String role);

    /** 登录名查询（学生=学号，教师/管理员=工号） */
    SysUser selectByUsername(@Param("username") String username);

    SysUser selectByStudentNo(@Param("studentNo") String studentNo);

    int countByUsername(@Param("username") String username);

    int countByStudentNo(@Param("studentNo") String studentNo);

    /** 按角色统计（管理员概览：教师数 / 学生数） */
    int countByRole(@Param("role") String role);

    int insert(SysUser user);

    /** 启用 / 停用 */
    int updateEnabled(@Param("id") Long id, @Param("enabled") Integer enabled);

    /** 重置 / 修改密码（BCrypt 哈希） */
    int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);

    /** 登录成功：清零失败次数与锁定时间，记录最近登录时间 */
    int updateLoginSuccess(@Param("id") Long id, @Param("lastLoginAt") LocalDateTime lastLoginAt);

    /** 登录失败：累加失败次数，必要时写入锁定截止时间 */
    int updateLoginFail(@Param("id") Long id,
                        @Param("failCount") Integer failCount,
                        @Param("lockUntil") LocalDateTime lockUntil);

    // ================= 教师管理（管理员端） =================

    List<SysUser> selectTeacherPage(@Param("keyword") String keyword,
                                    @Param("enabled") Integer enabled,
                                    @Param("offset") int offset,
                                    @Param("size") int size);

    long countTeachers(@Param("keyword") String keyword,
                       @Param("enabled") Integer enabled);

    // ================= 批量导入学生名单 =================

    /** 按学号批量查询已注册学生 */
    List<SysUser> selectByStudentNos(@Param("studentNos") Collection<String> studentNos);
}
