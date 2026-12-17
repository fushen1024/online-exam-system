package com.exam.controller.teacher;

import com.exam.common.ApiResponse;
import com.exam.common.BizException;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.proctor.CameraSnapshotVO;
import com.exam.dto.proctor.MediaFileVO;
import com.exam.dto.proctor.MonitorBoardVO;
import com.exam.dto.proctor.ProctorLogVO;
import com.exam.dto.proctor.ScreenRecordVO;
import com.exam.entity.Exam;
import com.exam.service.proctor.ProctorService;
import com.exam.service.storage.MediaStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 教师端：监考（F-70 ~ F-77、docs/03 4.6、docs/05 第 11 章）。
 * <p>
 * <b>安全红线</b>：所有接口都校验 {@code exam.teacher_id == 当前登录教师}；
 * 录屏与抓拍只能经本 Controller 的鉴权接口读取，<b>禁止把存储目录配成静态资源</b>。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("teacherMonitorController")
@RequestMapping("/teacher/monitor")
public class MonitorController {

    private static final Logger log = LoggerFactory.getLogger(MonitorController.class);

    /** 每次读取的缓冲区大小 */
    private static final int BUFFER_SIZE = 64 * 1024;

    private final ProctorService proctorService;
    private final MediaStorageService mediaStorageService;

    @Autowired
    public MonitorController(ProctorService proctorService, MediaStorageService mediaStorageService) {
        this.proctorService = proctorService;
        this.mediaStorageService = mediaStorageService;
    }

    // ================= 页面 =================

    /** 监考看板页（每 10 秒轮询 board-data） */
    @GetMapping("/board")
    public String board(@RequestParam("examId") Long examId, Model model) {
        LoginUser user = WebUtil.requireUser();
        // 校验考试归属当前教师
        Exam exam = proctorService.requireOwnedExam(user.getUserId(), examId);
        model.addAttribute("pageTitle", "监考看板 - " + exam.getTitle());
        model.addAttribute("examId", exam.getId());
        model.addAttribute("examTitle", exam.getTitle());
        model.addAttribute("examStatus", exam.getStatus());
        return "teacher/monitor-board";
    }

    /** 某学生监考日志页（时间线） */
    @GetMapping("/log-page")
    public String logPage(@RequestParam("paperId") Long paperId, Model model) {
        LoginUser user = WebUtil.requireUser();
        // 归属校验在 Service 内完成（试卷 → 考试 → teacher_id）
        List<ProctorLogVO> logs = proctorService.listLogs(user.getUserId(), paperId);
        model.addAttribute("pageTitle", "监考日志");
        model.addAttribute("paperId", paperId);
        model.addAttribute("logs", logs);
        return "teacher/monitor-log";
    }

    // ================= 看板数据 =================

    /** 看板数据 JSON（每 10 秒轮询），remainingSeconds 由服务端计算 */
    @GetMapping("/board-data")
    @ResponseBody
    public ApiResponse<MonitorBoardVO> boardData(@RequestParam("examId") Long examId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(proctorService.getBoard(user.getUserId(), examId));
    }

    /** 某学生监考日志时间线 JSON */
    @GetMapping("/logs")
    @ResponseBody
    public ApiResponse<List<ProctorLogVO>> logs(@RequestParam("paperId") Long paperId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(proctorService.listLogs(user.getUserId(), paperId));
    }

    /** 某学生录屏分片列表（按 chunk_index 升序） */
    @GetMapping("/records")
    @ResponseBody
    public ApiResponse<List<ScreenRecordVO>> records(@RequestParam("paperId") Long paperId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(proctorService.listRecords(user.getUserId(), paperId));
    }

    /** 某学生摄像头抓拍列表（按 captured_at 升序） */
    @GetMapping("/snapshots")
    @ResponseBody
    public ApiResponse<List<CameraSnapshotVO>> snapshots(@RequestParam("paperId") Long paperId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(proctorService.listSnapshots(user.getUserId(), paperId));
    }

    // ================= 鉴权文件读取 =================

    /**
     * 播放 / 下载录屏分片（鉴权）。
     * <p>
     * 必须校验 {@code exam.teacher_id == 当前登录教师}，否则 403。
     */
    @GetMapping("/record/{id}")
    public void record(@PathVariable("id") Long id,
                       @RequestParam(value = "download", required = false, defaultValue = "false") boolean download,
                       HttpServletResponse response) throws IOException {
        LoginUser user = WebUtil.requireUser();
        MediaFileVO file = mediaStorageService.loadRecord(user.getUserId(), id);
        writeFile(file, download, response);
    }

    /**
     * 查看抓拍图片（鉴权）。
     * <p>
     * 必须校验 {@code exam.teacher_id == 当前登录教师}，否则 403。
     */
    @GetMapping("/snapshot/{id}")
    public void snapshot(@PathVariable("id") Long id,
                         @RequestParam(value = "download", required = false, defaultValue = "false") boolean download,
                         HttpServletResponse response) throws IOException {
        LoginUser user = WebUtil.requireUser();
        MediaFileVO file = mediaStorageService.loadSnapshot(user.getUserId(), id);
        writeFile(file, download, response);
    }

    // ================= 教师操作 =================

    /** 手动强制交卷（submit_type = TEACHER_FORCE，写 TEACHER_FORCE 日志） */
    @PostMapping("/force-submit")
    @ResponseBody
    public ApiResponse<Void> forceSubmit(@RequestParam("paperId") Long paperId) {
        LoginUser user = WebUtil.requireUser();
        proctorService.forceSubmit(user.getUserId(), paperId);
        return ApiResponse.ok("已强制该学生交卷", null);
    }

    /** 定位放行（置 location_bypass = 1，写 LOCATION_BYPASS 日志） */
    @PostMapping("/location-bypass")
    @ResponseBody
    public ApiResponse<Void> locationBypass(@RequestParam(value = "paperId", required = false) Long paperId,
                                            @RequestParam(value = "examId", required = false) Long examId,
                                            @RequestParam(value = "studentId", required = false) Long studentId,
                                            @RequestParam(value = "bypass", defaultValue = "true") boolean bypass) {
        LoginUser user = WebUtil.requireUser();
        if (paperId == null && (examId == null || studentId == null)) {
            throw BizException.badRequest("缺少参数 paperId（或 examId + studentId）");
        }
        proctorService.locationBypass(user.getUserId(), examId, paperId, studentId, bypass);
        return ApiResponse.ok(bypass ? "已放行该学生的定位校验" : "已撤销定位放行", null);
    }

    // ================= 内部方法 =================

    /** 以正确的 Content-Type / Content-Disposition 输出文件 */
    private void writeFile(MediaFileVO file, boolean download, HttpServletResponse response) throws IOException {
        Path path = mediaStorageService.resolvePath(file.getRelativePath());

        response.setContentType(file.getContentType());
        response.setContentLengthLong(Files.size(path));
        // 禁止被浏览器嗅探类型
        response.setHeader("X-Content-Type-Options", "nosniff");
        // 禁止缓存，避免越权复用
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        String disposition = (download ? "attachment" : "inline") + "; filename=\""
                + URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8) + "\"";
        response.setHeader("Content-Disposition", disposition);

        try (OutputStream out = response.getOutputStream()) {
            Files.copy(path, out);
        } catch (IOException e) {
            // 响应已提交时无法再写错误页，仅记日志
            log.warn("输出媒体文件失败 id={} path={}", file.getId(), file.getRelativePath(), e);
        }
    }
}
