package com.exam.service.clazz.impl;

import com.exam.common.BizException;
import com.exam.common.ExamStatus;
import com.exam.common.MsgType;
import com.exam.common.PageResult;
import com.exam.dto.clazz.ClassMemberVO;
import com.exam.dto.clazz.ClassNotifyRequest;
import com.exam.dto.clazz.ClassSaveRequest;
import com.exam.dto.clazz.ClassVO;
import com.exam.dto.clazz.ImportReport;
import com.exam.dto.clazz.JoinClassResult;
import com.exam.dto.clazz.StudentClassVO;
import com.exam.dto.auth.StudentAccountResult;
import com.exam.entity.ClassInfo;
import com.exam.entity.ClassMember;
import com.exam.entity.Exam;
import com.exam.entity.SysUser;
import com.exam.mapper.ClassInfoMapper;
import com.exam.mapper.ClassMemberMapper;
import com.exam.mapper.ClassQueryMapper;
import com.exam.mapper.ExamMapper;
import com.exam.service.auth.AccountValidator;
import com.exam.service.clazz.ClassService;
import com.exam.service.message.MessageService;
import com.exam.service.user.UserService;
import com.exam.util.ClassCodeUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 班级服务实现。
 */
@Service
public class ClassServiceImpl implements ClassService {

    private static final Logger log = LoggerFactory.getLogger(ClassServiceImpl.class);

    /** 班级码生成最大重试次数 */
    private static final int CODE_MAX_RETRY = 10;
    /** CSV 单次导入最大行数 */
    private static final int IMPORT_MAX_ROWS = 2000;

    private final ClassInfoMapper classInfoMapper;
    private final ClassMemberMapper classMemberMapper;
    private final ClassQueryMapper classQueryMapper;
    private final ExamMapper examMapper;
    private final UserService userService;
    private final MessageService messageService;

    @Autowired
    public ClassServiceImpl(ClassInfoMapper classInfoMapper,
                            ClassMemberMapper classMemberMapper,
                            ClassQueryMapper classQueryMapper,
                            ExamMapper examMapper,
                            UserService userService,
                            MessageService messageService) {
        this.classInfoMapper = classInfoMapper;
        this.classMemberMapper = classMemberMapper;
        this.classQueryMapper = classQueryMapper;
        this.examMapper = examMapper;
        this.userService = userService;
        this.messageService = messageService;
    }

    // ================= 教师端 =================

    @Override
    public PageResult<ClassVO> pageMyClasses(Long teacherId, String keyword, Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size);
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        long total = classInfoMapper.countByTeacher(teacherId, kw);
        if (total <= 0) {
            return PageResult.empty(p, s);
        }
        List<ClassInfo> list = classInfoMapper.selectByTeacherPage(teacherId, kw, PageResult.offset(p, s), s);
        List<ClassVO> vos = new ArrayList<>(list.size());
        for (ClassInfo c : list) {
            vos.add(toClassVO(c));
        }
        return PageResult.of(vos, total, p, s);
    }

    @Override
    public List<ClassVO> listMyClasses(Long teacherId) {
        List<ClassInfo> list = classInfoMapper.selectByTeacher(teacherId);
        List<ClassVO> vos = new ArrayList<>(list.size());
        for (ClassInfo c : list) {
            vos.add(toClassVO(c));
        }
        return vos;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassVO createClass(Long teacherId, ClassSaveRequest request) {
        String name = requireClassName(request == null ? null : request.getName());
        String description = normalizeDescription(request == null ? null : request.getDescription());

        ClassInfo classInfo = new ClassInfo();
        classInfo.setName(name);
        classInfo.setClassCode(generateUniqueCode());
        classInfo.setTeacherId(teacherId);
        classInfo.setDescription(description);
        classInfo.setStudentCount(0);
        classInfoMapper.insert(classInfo);
        log.info("教师创建班级 classId={} teacherId={} code={}", classInfo.getId(), teacherId, classInfo.getClassCode());
        return toClassVO(classInfo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassVO updateClass(Long teacherId, ClassSaveRequest request) {
        if (request == null || request.getId() == null) {
            throw BizException.badRequest("班级 ID 不能为空");
        }
        ClassInfo exists = requireOwnedClass(teacherId, request.getId());
        String name = requireClassName(request.getName());
        String description = normalizeDescription(request.getDescription());

        ClassInfo update = new ClassInfo();
        update.setId(exists.getId());
        update.setTeacherId(teacherId);
        update.setName(name);
        update.setDescription(description);
        int rows = classInfoMapper.update(update);
        if (rows == 0) {
            throw BizException.notFound("班级不存在或无权操作");
        }
        exists.setName(name);
        exists.setDescription(description);
        return toClassVO(exists);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteClass(Long teacherId, Long classId) {
        ClassInfo exists = requireOwnedClass(teacherId, classId);

        // B-15：存在进行中考试时拒绝删除；已发布未开始的考试同样不可删除，避免学生端出现孤儿考试
        List<Exam> exams = examMapper.selectByClassId(exists.getId());
        if (exams != null) {
            for (Exam exam : exams) {
                String status = exam.getStatus();
                if (ExamStatus.ONGOING.equals(status) || ExamStatus.PUBLISHED.equals(status)) {
                    throw BizException.conflict("班级「" + exists.getName() + "」存在进行中或已发布的考试（"
                            + exam.getTitle() + "），无法删除");
                }
            }
        }

        classMemberMapper.deleteByClassId(exists.getId());
        int rows = classInfoMapper.deleteByIdAndTeacher(exists.getId(), teacherId);
        if (rows == 0) {
            throw BizException.notFound("班级不存在或无权操作");
        }
        log.info("教师删除班级 classId={} teacherId={}", exists.getId(), teacherId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String regenClassCode(Long teacherId, Long classId) {
        ClassInfo exists = requireOwnedClass(teacherId, classId);
        String code = generateUniqueCode();
        int rows = classInfoMapper.updateClassCode(exists.getId(), teacherId, code);
        if (rows == 0) {
            throw BizException.notFound("班级不存在或无权操作");
        }
        log.info("教师重新生成班级码 classId={} teacherId={} code={}", exists.getId(), teacherId, code);
        return code;
    }

    @Override
    public PageResult<ClassMemberVO> pageMembers(Long teacherId, Long classId, Integer page, Integer size) {
        ClassInfo exists = requireOwnedClass(teacherId, classId);
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size);

        long total = classMemberMapper.countMembersByTeacher(exists.getId(), teacherId);
        if (total <= 0) {
            return PageResult.empty(p, s);
        }
        List<ClassMember> list = classMemberMapper.selectMembersPage(exists.getId(), teacherId,
                PageResult.offset(p, s), s);
        List<ClassMemberVO> vos = new ArrayList<>(list.size());
        for (ClassMember m : list) {
            ClassMemberVO vo = new ClassMemberVO();
            vo.setStudentId(m.getStudentId());
            vo.setStudentNo(m.getStudentNo());
            vo.setRealName(m.getRealName());
            vo.setUsername(m.getUsername());
            vo.setJoinedAt(m.getJoinedAt());
            vos.add(vo);
        }
        return PageResult.of(vos, total, p, s);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long teacherId, Long classId, Long studentId) {
        if (studentId == null) {
            throw BizException.badRequest("学生 ID 不能为空");
        }
        ClassInfo exists = requireOwnedClass(teacherId, classId);
        int rows = classMemberMapper.deleteByClassAndStudent(exists.getId(), studentId, teacherId);
        if (rows == 0) {
            throw BizException.notFound("该学生不在班级中");
        }
        classInfoMapper.refreshStudentCount(exists.getId());
        log.info("教师移除班级成员 classId={} studentId={} teacherId={}", exists.getId(), studentId, teacherId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportReport importStudents(Long teacherId, Long classId, MultipartFile file) {
        ClassInfo exists = requireOwnedClass(teacherId, classId);
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("请选择要导入的 CSV 文件");
        }

        String text;
        try {
            text = decode(file.getBytes());
        } catch (IOException e) {
            throw BizException.badRequest("读取上传文件失败，请重试");
        }
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }

        String[] lines = text.split("\\r\\n|\\n|\\r");
        ImportReport report = new ImportReport();

        for (int i = 0; i < lines.length; i++) {
            int rowNo = i + 1;
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] cells = line.split(",", 2);
            String rawNo = unquote(cells[0]);
            String rawName = cells.length > 1 ? unquote(cells[1]) : "";

            // 跳过表头
            if (i == 0 && isHeader(rawNo)) {
                continue;
            }
            if (rawNo.isEmpty() && rawName.isEmpty()) {
                continue;
            }
            if (report.getTotal() >= IMPORT_MAX_ROWS) {
                throw BizException.badRequest("单次导入最多 " + IMPORT_MAX_ROWS + " 行，请分批导入");
            }
            report.setTotal(report.getTotal() + 1);

            // 行级校验（此处抛出的异常尚未产生任何写操作，可安全记录为失败行）
            String studentNo;
            String realName;
            try {
                studentNo = AccountValidator.requireStudentNo(rawNo);
                realName = AccountValidator.requireRealName(rawName);
            } catch (BizException e) {
                report.addFail(rowNo, rawNo, e.getMessage());
                continue;
            }

            SysUser registered = userService.getByStudentNo(studentNo);
            if (registered == null) {
                report.addFail(rowNo, studentNo, "学生尚未注册，请先注册再导入");
                continue;
            }
            StudentAccountResult account = StudentAccountResult.of(registered.getId(), false, null);
            if (account.isCreated()) {
                report.setCreatedCount(report.getCreatedCount() + 1);
            } else {
                report.setExistedCount(report.getExistedCount() + 1);
            }

            if (classMemberMapper.countByClassAndStudent(exists.getId(), account.getUserId()) > 0) {
                report.setSkippedCount(report.getSkippedCount() + 1);
                continue;
            }
            ClassMember member = new ClassMember();
            member.setClassId(exists.getId());
            member.setStudentId(account.getUserId());
            member.setJoinedAt(LocalDateTime.now());
            classMemberMapper.insert(member);
            report.setJoinedCount(report.getJoinedCount() + 1);
        }

        classInfoMapper.refreshStudentCount(exists.getId());
        log.info("教师导入学生名单 classId={} teacherId={} total={} created={} joined={} failed={}",
                exists.getId(), teacherId, report.getTotal(), report.getCreatedCount(),
                report.getJoinedCount(), report.getFailedCount());
        return report;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int notifyClass(Long teacherId, ClassNotifyRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写通知内容");
        }
        ClassInfo exists = requireOwnedClass(teacherId, request.getClassId());
        messageService.sendToClass(teacherId, exists.getId(), MsgType.CLASS,
                request.getTitle(), request.getContent(), exists.getId());
        return classQueryMapper.countMembers(exists.getId());
    }

    @Override
    public int countMyClasses(Long teacherId) {
        return (int) classInfoMapper.countByTeacher(teacherId, null);
    }

    @Override
    public int countMyStudents(Long teacherId) {
        return classMemberMapper.countDistinctStudentsByTeacher(teacherId);
    }

    @Override
    public ClassInfo requireOwnedClass(Long teacherId, Long classId) {
        if (classId == null) {
            throw BizException.badRequest("班级 ID 不能为空");
        }
        ClassInfo classInfo = classQueryMapper.selectByIdAndTeacher(classId, teacherId);
        if (classInfo == null) {
            throw BizException.notFound("班级不存在或无权访问");
        }
        return classInfo;
    }

    // ================= 学生端 =================

    @Override
    public List<StudentClassVO> listStudentClasses(Long studentId) {
        return classInfoMapper.selectByStudent(studentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public JoinClassResult joinClass(Long studentId, String classCode) {
        if (classCode == null || classCode.isBlank()) {
            throw BizException.badRequest("请输入班级码");
        }
        String code = classCode.trim().toUpperCase();
        ClassInfo classInfo = classInfoMapper.selectByClassCode(code);
        if (classInfo == null) {
            throw BizException.notFound("班级码无效，请核对后重试");
        }
        if (classMemberMapper.countByClassAndStudent(classInfo.getId(), studentId) > 0) {
            // F-91：已在班级中则提示，不算失败
            return JoinClassResult.of(classInfo.getId(), classInfo.getName(), false);
        }

        ClassMember member = new ClassMember();
        member.setClassId(classInfo.getId());
        member.setStudentId(studentId);
        member.setJoinedAt(LocalDateTime.now());
        classMemberMapper.insert(member);
        classInfoMapper.refreshStudentCount(classInfo.getId());
        log.info("学生加入班级 classId={} studentId={}", classInfo.getId(), studentId);
        return JoinClassResult.of(classInfo.getId(), classInfo.getName(), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void quitClass(Long studentId, Long classId) {
        if (classId == null) {
            throw BizException.badRequest("班级 ID 不能为空");
        }
        int rows = classMemberMapper.deleteByStudent(classId, studentId);
        if (rows == 0) {
            throw BizException.notFound("您不在该班级中");
        }
        classInfoMapper.refreshStudentCount(classId);
        log.info("学生退出班级 classId={} studentId={}", classId, studentId);
    }

    // ================= 内部方法 =================

    private ClassVO toClassVO(ClassInfo c) {
        ClassVO vo = new ClassVO();
        vo.setId(c.getId());
        vo.setName(c.getName());
        vo.setClassCode(c.getClassCode());
        vo.setDescription(c.getDescription());
        vo.setStudentCount(c.getStudentCount() == null ? 0 : c.getStudentCount());
        vo.setCreatedAt(c.getCreatedAt());
        return vo;
    }

    private String requireClassName(String name) {
        String v = name == null ? null : name.trim();
        if (v == null || v.isEmpty()) {
            throw BizException.badRequest("班级名称不能为空");
        }
        if (v.length() > 100) {
            throw BizException.badRequest("班级名称不能超过 100 位");
        }
        return v;
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String v = description.trim();
        if (v.isEmpty()) {
            return null;
        }
        if (v.length() > 255) {
            throw BizException.badRequest("班级描述不能超过 255 位");
        }
        return v;
    }

    /** 生成 6 位唯一班级码，最多重试 10 次 */
    private String generateUniqueCode() {
        for (int i = 0; i < CODE_MAX_RETRY; i++) {
            String code = ClassCodeUtil.generate();
            if (classInfoMapper.countByClassCode(code) == 0) {
                return code;
            }
        }
        throw BizException.conflict("班级码生成失败，请重试");
    }

    private boolean isHeader(String firstCell) {
        String v = firstCell == null ? "" : firstCell.trim();
        return v.contains("学号") || "studentno".equalsIgnoreCase(v) || "student_no".equalsIgnoreCase(v);
    }

    private String unquote(String value) {
        if (value == null) {
            return "";
        }
        String v = value.trim();
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
            v = v.substring(1, v.length() - 1).trim();
        }
        return v;
    }

    /** 优先按 UTF-8 解码，失败时回退 GBK（兼容 Excel 导出的 CSV） */
    private String decode(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            return new String(bytes, Charset.forName("GBK"));
        }
    }
}
