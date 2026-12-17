package com.exam.controller.student;

import com.exam.common.ApiResponse;
import com.exam.common.BizException;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.proctor.ProctorEventRequest;
import com.exam.dto.proctor.ProctorEventResult;
import com.exam.dto.proctor.ProctorStatusVO;
import com.exam.dto.proctor.RecordChunkResult;
import com.exam.dto.proctor.SnapshotResult;
import com.exam.entity.ExamPaper;
import com.exam.service.proctor.ProctorService;
import com.exam.service.storage.MediaStorageService;
import com.exam.service.studentexam.StudentExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

/**
 * 学生端：监考上报（docs/03 5.6 ~ 5.9、docs/05 第 5 ~ 7 章）。
 * <p>
 * <b>前端只上报单次事件，绝不上传累计次数</b>；切屏计数与强制交卷由服务端裁决。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("studentProctorController")
@RequestMapping("/student/proctor")
public class ProctorController {

    private final ProctorService proctorService;
    private final StudentExamService studentExamService;
    private final MediaStorageService mediaStorageService;

    @Autowired
    public ProctorController(ProctorService proctorService,
                             StudentExamService studentExamService,
                             MediaStorageService mediaStorageService) {
        this.proctorService = proctorService;
        this.studentExamService = studentExamService;
        this.mediaStorageService = mediaStorageService;
    }

    /**
     * 上报监考事件。
     * <p>
     * 返回 {@code forceSubmitted=true} 时前端应立即停止作答与录制并跳结果页。
     */
    @PostMapping("/event")
    @ResponseBody
    public ApiResponse<ProctorEventResult> event(@RequestBody ProctorEventRequest request) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(proctorService.reportEvent(user.getUserId(), request));
    }

    /** 每 15 秒轮询服务端状态（是否被强制交卷 / 剩余时间） */
    @GetMapping("/status")
    @ResponseBody
    public ApiResponse<ProctorStatusVO> status(@RequestParam("paperId") Long paperId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(proctorService.getStatus(user.getUserId(), paperId));
    }

    /**
     * 上传录屏分片（multipart/form-data：paperId / chunkIndex / durationMs / file，≤10MB）。
     * <p>
     * {@code (paper_id, chunk_index)} 唯一，重复上传覆盖。
     */
    @PostMapping("/record-chunk")
    @ResponseBody
    public ApiResponse<RecordChunkResult> recordChunk(@RequestParam("paperId") Long paperId,
                                                      @RequestParam("chunkIndex") Integer chunkIndex,
                                                      @RequestParam(value = "durationMs", required = false) Integer durationMs,
                                                      @RequestParam("file") MultipartFile file) {
        LoginUser user = WebUtil.requireUser();
        ExamPaper paper = requireOwnedPaper(user, paperId);
        return ApiResponse.ok(mediaStorageService.saveRecordChunk(paper, chunkIndex, durationMs, file));
    }

    /** 上传摄像头抓拍（multipart/form-data：paperId / file，JPEG ≤2MB） */
    @PostMapping("/snapshot")
    @ResponseBody
    public ApiResponse<SnapshotResult> snapshot(@RequestParam("paperId") Long paperId,
                                                @RequestParam("file") MultipartFile file) {
        LoginUser user = WebUtil.requireUser();
        ExamPaper paper = requireOwnedPaper(user, paperId);
        return ApiResponse.ok(mediaStorageService.saveSnapshot(paper, file));
    }

    /** 必须校验 paper.student_id == 当前学生 */
    private ExamPaper requireOwnedPaper(LoginUser user, Long paperId) {
        if (paperId == null) {
            throw BizException.badRequest("缺少参数 paperId");
        }
        return studentExamService.requireOwnedPaper(user.getUserId(), paperId);
    }
}
