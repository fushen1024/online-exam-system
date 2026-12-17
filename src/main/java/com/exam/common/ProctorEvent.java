package com.exam.common;

/**
 * 监考事件类型（docs/02 3.15）。切屏类事件计入切屏总次数。
 */
public final class ProctorEvent {

    private ProctorEvent() {
    }

    public static final String SWITCH_TAB = "SWITCH_TAB";
    public static final String EXIT_FULLSCREEN = "EXIT_FULLSCREEN";
    public static final String MULTI_TAB = "MULTI_TAB";
    public static final String RECORD_START = "RECORD_START";
    public static final String RECORD_STOP = "RECORD_STOP";
    public static final String RECORD_UPLOAD_FAIL = "RECORD_UPLOAD_FAIL";
    public static final String CAMERA_START = "CAMERA_START";
    public static final String CAMERA_STOP = "CAMERA_STOP";
    public static final String CAMERA_UPLOAD_FAIL = "CAMERA_UPLOAD_FAIL";
    public static final String COPY_ATTEMPT = "COPY_ATTEMPT";
    public static final String DEVTOOL_ATTEMPT = "DEVTOOL_ATTEMPT";
    public static final String LOCATION_DENIED = "LOCATION_DENIED";
    public static final String LOCATION_OUT = "LOCATION_OUT";
    /** 定位精度不足（容差机制，不判定为作弊，仅提示重试） */
    public static final String LOCATION_LOW_ACCURACY = "LOCATION_LOW_ACCURACY";
    public static final String LOCATION_BYPASS = "LOCATION_BYPASS";
    public static final String FORCE_SUBMIT = "FORCE_SUBMIT";
    public static final String RECONNECT = "RECONNECT";
    public static final String TEACHER_FORCE = "TEACHER_FORCE";
    public static final String LOCATION_PASS = "LOCATION_PASS";
    public static final String EXAM_START = "EXAM_START";
    public static final String SUBMIT = "SUBMIT";

    private static final java.util.Set<String> VALID = java.util.Set.of(
            SWITCH_TAB, EXIT_FULLSCREEN, MULTI_TAB,
            RECORD_START, RECORD_STOP, RECORD_UPLOAD_FAIL,
            CAMERA_START, CAMERA_STOP, CAMERA_UPLOAD_FAIL,
            COPY_ATTEMPT, DEVTOOL_ATTEMPT,
            LOCATION_DENIED, LOCATION_OUT, LOCATION_LOW_ACCURACY, LOCATION_BYPASS, LOCATION_PASS,
            FORCE_SUBMIT, RECONNECT, TEACHER_FORCE, EXAM_START, SUBMIT
    );

    public static boolean isValid(String eventType) {
        return eventType != null && VALID.contains(eventType);
    }

    /** 是否计入切屏总次数 */
    public static boolean countsAsSwitch(String eventType) {
        return SWITCH_TAB.equals(eventType) || EXIT_FULLSCREEN.equals(eventType);
    }

    /** 是否为异常事件（看板告警统计用） */
    public static boolean isAbnormal(String eventType) {
        if (eventType == null) {
            return false;
        }
        switch (eventType) {
            case SWITCH_TAB:
            case EXIT_FULLSCREEN:
            case MULTI_TAB:
            case RECORD_STOP:
            case RECORD_UPLOAD_FAIL:
            case CAMERA_STOP:
            case CAMERA_UPLOAD_FAIL:
            case COPY_ATTEMPT:
            case DEVTOOL_ATTEMPT:
            case LOCATION_DENIED:
            case LOCATION_OUT:
                return true;
            default:
                return false;
        }
    }

    public static String label(String eventType) {
        if (eventType == null) {
            return "";
        }
        switch (eventType) {
            case SWITCH_TAB: return "切屏";
            case EXIT_FULLSCREEN: return "退出全屏";
            case MULTI_TAB: return "多标签页";
            case RECORD_START: return "录屏启动成功";
            case RECORD_STOP: return "录屏中断";
            case RECORD_UPLOAD_FAIL: return "录屏分片上传失败";
            case CAMERA_START: return "摄像头启动成功";
            case CAMERA_STOP: return "摄像头中断";
            case CAMERA_UPLOAD_FAIL: return "抓拍上传失败";
            case COPY_ATTEMPT: return "尝试复制/粘贴/右键";
            case DEVTOOL_ATTEMPT: return "尝试打开开发者工具";
            case LOCATION_DENIED: return "定位授权被拒";
            case LOCATION_OUT: return "定位超出范围";
            case LOCATION_LOW_ACCURACY: return "定位精度不足";
            case LOCATION_BYPASS: return "教师手动放行";
            case LOCATION_PASS: return "定位通过";
            case FORCE_SUBMIT: return "强制交卷";
            case RECONNECT: return "断线重连";
            case TEACHER_FORCE: return "教师手动强制交卷";
            case EXAM_START: return "考试开始";
            case SUBMIT: return "交卷";
            default: return eventType;
        }
    }
}
