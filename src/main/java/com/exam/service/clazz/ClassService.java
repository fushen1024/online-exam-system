package com.exam.service.clazz;

import com.exam.common.PageResult;
import com.exam.dto.clazz.ClassMemberVO;
import com.exam.dto.clazz.ClassNotifyRequest;
import com.exam.dto.clazz.ClassSaveRequest;
import com.exam.dto.clazz.ClassVO;
import com.exam.dto.clazz.ImportReport;
import com.exam.dto.clazz.JoinClassResult;
import com.exam.dto.clazz.StudentClassVO;
import com.exam.entity.ClassInfo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 班级服务（教师端班级管理 + 学生端加入 / 退出）。
 * <p>
 * 教师端所有方法必须带 teacherId 条件，学生端所有方法必须带 studentId 条件。
 */
public interface ClassService {

    // ================= 教师端 =================

    /** 教师端班级分页列表 */
    PageResult<ClassVO> pageMyClasses(Long teacherId, String keyword, Integer page, Integer size);

    /** 教师端班级全量列表（下拉用） */
    List<ClassVO> listMyClasses(Long teacherId);

    /** 创建班级，自动生成 6 位唯一班级码 */
    ClassVO createClass(Long teacherId, ClassSaveRequest request);

    /** 编辑班级 */
    ClassVO updateClass(Long teacherId, ClassSaveRequest request);

    /** 删除班级；存在进行中或已发布的考试时拒绝（409） */
    void deleteClass(Long teacherId, Long classId);

    /** 重新生成班级码，返回新班级码 */
    String regenClassCode(Long teacherId, Long classId);

    /** 班级成员分页列表（学号、姓名、加入时间） */
    PageResult<ClassMemberVO> pageMembers(Long teacherId, Long classId, Integer page, Integer size);

    /** 移除班级成员，同步维护 class_info.student_count */
    void removeMember(Long teacherId, Long classId, Long studentId);

    /** 批量导入学生名单 CSV（学号,姓名），仅关联已自行注册的学生账号 */
    ImportReport importStudents(Long teacherId, Long classId, MultipartFile file);

    /** 向班级全体学生发送班级通知，返回接收人数 */
    int notifyClass(Long teacherId, ClassNotifyRequest request);

    /** 教师名下班级数 */
    int countMyClasses(Long teacherId);

    /** 教师名下班级去重学生数 */
    int countMyStudents(Long teacherId);

    /** 校验班级归属当前教师，不存在或越权抛 404 */
    ClassInfo requireOwnedClass(Long teacherId, Long classId);

    // ================= 学生端 =================

    /** 我的班级列表 */
    List<StudentClassVO> listStudentClasses(Long studentId);

    /** 凭 6 位班级码加入班级；已在班级中时 joined=false（提示，不算失败） */
    JoinClassResult joinClass(Long studentId, String classCode);

    /** 退出班级，同步维护 class_info.student_count */
    void quitClass(Long studentId, Long classId);
}
