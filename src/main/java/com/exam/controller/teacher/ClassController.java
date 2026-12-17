package com.exam.controller.teacher;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.PageResult;
import com.exam.common.WebUtil;
import com.exam.dto.clazz.ClassMemberVO;
import com.exam.dto.clazz.ClassNotifyRequest;
import com.exam.dto.clazz.ClassSaveRequest;
import com.exam.dto.clazz.ClassVO;
import com.exam.dto.clazz.ImportReport;
import com.exam.entity.ClassInfo;
import com.exam.service.clazz.ClassService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 教师端：班级管理（F-20 ~ F-24）。
 * <p>
 * 所有查询与变更均带 {@code teacher_id} 条件。
 * <p>
 * 显式指定 bean 名，避免与 {@code com.exam.controller.student.ClassController} 冲突。
 */
@Controller("teacherClassController")
@RequestMapping("/teacher/class")
public class ClassController {

    private final ClassService classService;

    @Autowired
    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    // ================= 页面 =================

    /** 班级列表页 */
    @GetMapping("/list")
    public String list(Model model) {
        model.addAttribute("pageTitle", "班级管理");
        return "teacher/class-list";
    }

    /** 成员列表页 */
    @GetMapping("/members")
    public String members(@RequestParam("classId") Long classId, Model model) {
        LoginUser user = WebUtil.requireUser();
        ClassInfo classInfo = classService.requireOwnedClass(user.getUserId(), classId);
        model.addAttribute("pageTitle", "班级成员 - " + classInfo.getName());
        model.addAttribute("classInfo", classInfo);
        return "teacher/class-members";
    }

    // ================= JSON =================

    /** 班级分页 JSON */
    @GetMapping("/page")
    @ResponseBody
    public ApiResponse<PageResult<ClassVO>> page(@RequestParam(value = "keyword", required = false) String keyword,
                                                 @RequestParam(value = "page", required = false) Integer page,
                                                 @RequestParam(value = "size", required = false) Integer size) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(classService.pageMyClasses(user.getUserId(), keyword, page, size));
    }

    /** 成员分页 JSON */
    @GetMapping("/members/page")
    @ResponseBody
    public ApiResponse<PageResult<ClassMemberVO>> memberPage(@RequestParam("classId") Long classId,
                                                             @RequestParam(value = "page", required = false) Integer page,
                                                             @RequestParam(value = "size", required = false) Integer size) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(classService.pageMembers(user.getUserId(), classId, page, size));
    }

    // ================= 操作 =================

    /** 创建班级（自动生成 6 位唯一班级码） */
    @PostMapping("/create")
    @ResponseBody
    public ApiResponse<ClassVO> create(ClassSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok("班级创建成功", classService.createClass(user.getUserId(), request));
    }

    /** 编辑班级 */
    @PostMapping("/update")
    @ResponseBody
    public ApiResponse<ClassVO> update(ClassSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok("班级信息已保存", classService.updateClass(user.getUserId(), request));
    }

    /** 删除班级（存在进行中考试时返回 409） */
    @PostMapping("/delete")
    @ResponseBody
    public ApiResponse<Void> delete(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        classService.deleteClass(user.getUserId(), id);
        return ApiResponse.ok("班级已删除", null);
    }

    /** 重新生成班级码 */
    @PostMapping("/regen-code")
    @ResponseBody
    public ApiResponse<Map<String, Object>> regenCode(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        String code = classService.regenClassCode(user.getUserId(), id);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("classCode", code);
        return ApiResponse.ok("班级码已重新生成", data);
    }

    /** 移除班级成员 */
    @PostMapping("/remove-member")
    @ResponseBody
    public ApiResponse<Void> removeMember(@RequestParam("classId") Long classId,
                                          @RequestParam("studentId") Long studentId) {
        LoginUser user = WebUtil.requireUser();
        classService.removeMember(user.getUserId(), classId, studentId);
        return ApiResponse.ok("已移除该成员", null);
    }

    /** 批量导入学生名单 CSV（学号,姓名） */
    @PostMapping("/import-students")
    @ResponseBody
    public ApiResponse<ImportReport> importStudents(@RequestParam("classId") Long classId,
                                                    @RequestParam("file") MultipartFile file) {
        LoginUser user = WebUtil.requireUser();
        ImportReport report = classService.importStudents(user.getUserId(), classId, file);
        return ApiResponse.ok("导入完成", report);
    }

    /** 向班级全体学生发送班级通知 */
    @PostMapping("/notify")
    @ResponseBody
    public ApiResponse<Map<String, Object>> notifyClass(ClassNotifyRequest request) {
        LoginUser user = WebUtil.requireUser();
        int count = classService.notifyClass(user.getUserId(), request);
        Map<String, Object> data = new HashMap<>();
        data.put("receiverCount", count);
        if (count == 0) {
            return ApiResponse.ok("通知已发送，但当前班级暂无学生", data);
        }
        return ApiResponse.ok("通知已发送给 " + count + " 名学生", data);
    }
}
