package com.exam.interceptor;

import com.exam.common.ApiResponse;
import com.exam.common.BizException;
import com.exam.common.ErrorCode;
import com.exam.common.LoginUser;
import com.exam.common.PaperStatus;
import com.exam.common.WebUtil;
import com.exam.entity.ExamPaper;
import com.exam.mapper.ExamPaperMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 考试守卫：{@code /student/exam/paper}、{@code /save-answer}、{@code /submit}
 * 必须携带本人且处于 IN_PROGRESS 的试卷（submit 允许已交卷幂等）。
 * 校验通过后把试卷放入 request 属性 {@code CURRENT_PAPER}。
 */
public class ExamGuardInterceptor implements HandlerInterceptor {

    public static final String ATTR_CURRENT_PAPER = "CURRENT_PAPER";

    @Autowired
    private ExamPaperMapper examPaperMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        LoginUser user = WebUtil.currentUser();
        if (user == null || !user.isStudent()) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ApiResponse.fail(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录"));
            return false;
        }
        String paperIdStr = request.getParameter("paperId");
        if (paperIdStr == null || paperIdStr.isBlank()) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ApiResponse.fail(ErrorCode.BAD_REQUEST, "缺少参数 paperId"));
            return false;
        }
        long paperId;
        try {
            paperId = Long.parseLong(paperIdStr.trim());
        } catch (NumberFormatException e) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ApiResponse.fail(ErrorCode.BAD_REQUEST, "paperId 格式错误"));
            return false;
        }
        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null || !user.getUserId().equals(paper.getStudentId())) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ApiResponse.fail(ErrorCode.FORBIDDEN, "无权访问该试卷"));
            return false;
        }
        boolean isSubmit = request.getRequestURI().endsWith("/submit");
        if (!PaperStatus.IN_PROGRESS.equals(paper.getStatus()) && !isSubmit) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ApiResponse.fail(ErrorCode.CONFLICT, "试卷已交卷，无法继续作答"));
            return false;
        }
        request.setAttribute(ATTR_CURRENT_PAPER, paper);
        return true;
    }

    /** 从请求属性中取出当前试卷，未经过拦截器时抛 400 */
    public static ExamPaper currentPaper(HttpServletRequest request) {
        Object obj = request.getAttribute(ATTR_CURRENT_PAPER);
        if (!(obj instanceof ExamPaper)) {
            throw BizException.badRequest("缺少参数 paperId");
        }
        return (ExamPaper) obj;
    }
}
