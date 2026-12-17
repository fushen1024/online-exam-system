package com.exam.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.stream.Collectors;

/**
 * 全局异常处理。业务异常统一返回 HTTP 200 + 非 0 code；
 * 页面请求返回错误视图，AJAX 请求返回 JSON。
 */
@org.springframework.web.bind.annotation.ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public Object handleBiz(BizException ex, HttpServletRequest request, HttpServletResponse response) {
        log.warn("业务异常 [{}] {} uri={}", ex.getCode(), ex.getMessage(), request.getRequestURI());
        if (WebUtil.expectsJson(request)) {
            // 必须用 ResponseEntity 写出响应体：@ExceptionHandler 方法没有 @ResponseBody，
            // 直接返回对象会被当作视图名解析（导致 404 页面）。
            return new ResponseEntity<>(
                    ApiResponse.fail(ex.getCode(), ex.getMessage(), ex.getData()), HttpStatus.OK);
        }
        // 页面请求：401 跳登录，其余跳错误页
        if (ex.getCode() == ErrorCode.UNAUTHORIZED) {
            return new ModelAndView("redirect:/login");
        }
        ModelAndView mav = new ModelAndView("error/error");
        mav.addObject("code", ex.getCode());
        mav.addObject("message", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseBody
    public ApiResponse<Void> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        return ApiResponse.fail(ErrorCode.BAD_REQUEST, msg.isBlank() ? "参数校验失败" : msg);
    }

    @ExceptionHandler(BindException.class)
    @ResponseBody
    public ApiResponse<Void> handleBind(BindException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        return ApiResponse.fail(ErrorCode.BAD_REQUEST, msg.isBlank() ? "参数校验失败" : msg);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseBody
    public ApiResponse<Void> handleMissingParam(MissingServletRequestParameterException ex) {
        return ApiResponse.fail(ErrorCode.BAD_REQUEST, "缺少必填参数：" + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseBody
    public ApiResponse<Void> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ApiResponse.fail(ErrorCode.BAD_REQUEST, "参数类型错误：" + ex.getName());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseBody
    public ApiResponse<Void> handleUploadTooLarge(MaxUploadSizeExceededException ex) {
        return ApiResponse.fail(ErrorCode.BAD_REQUEST, "文件过大，单个文件最大支持 25MB");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseBody
    public ApiResponse<Void> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("参数非法：{}", ex.getMessage());
        return ApiResponse.fail(ErrorCode.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Object handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("未预期异常 uri={}", request.getRequestURI(), ex);
        if (WebUtil.expectsJson(request)) {
            return new ResponseEntity<>(
                    ApiResponse.fail(ErrorCode.SERVER_ERROR, "服务器内部错误：" + ex.getClass().getSimpleName()),
                    HttpStatus.OK);
        }
        ModelAndView mav = new ModelAndView("error/error");
        mav.addObject("code", ErrorCode.SERVER_ERROR);
        mav.addObject("message", "服务器内部错误，请稍后重试");
        return mav;
    }
}
