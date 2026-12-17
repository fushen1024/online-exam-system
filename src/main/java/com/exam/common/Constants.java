package com.exam.common;

/**
 * 全局常量：Session Key、角色、答案形态、状态枚举等。
 */
public final class Constants {

    private Constants() {
    }

    // ================= Session =================
    public static final String SESSION_LOGIN_USER = "LOGIN_USER";
    /** 同一浏览器多角色共存时，记录最后登录的角色（用于 /、/auth/me 等无角色前缀的路径） */
    public static final String SESSION_LAST_ROLE = "LAST_ROLE";
    public static final String SESSION_CSRF_TOKEN = "CSRF_TOKEN";
    public static final String CSRF_HEADER = "X-CSRF-Token";
    public static final String CSRF_PARAM = "_csrf";

    // ================= 登录安全 =================
    /** 连续失败锁定阈值 */
    public static final int LOGIN_FAIL_LIMIT = 5;
    /** 锁定时长（分钟） */
    public static final int LOGIN_LOCK_MINUTES = 10;

    // ================= 文件上传 =================
    /** 录屏分片上限 10MB */
    public static final long RECORD_CHUNK_MAX_BYTES = 10L * 1024 * 1024;
    /** 抓拍图片上限 2MB */
    public static final long SNAPSHOT_MAX_BYTES = 2L * 1024 * 1024;
    /** 题库 JSON 上限 20MB */
    public static final long IMPORT_MAX_BYTES = 20L * 1024 * 1024;

    // ================= 导入预览缓存 =================
    /** 导入预览缓存时长（分钟） */
    public static final int IMPORT_CACHE_MINUTES = 30;

    // ================= 监考 =================
    /** 切屏去重窗口（毫秒），前端使用 */
    public static final int SWITCH_DEDUP_MS = 1000;
    /** 定位精度容差（米） */
    public static final double LOCATION_ACCURACY_TOLERANCE = 50.0;
    /** 地球半径（米） */
    public static final double EARTH_RADIUS_M = 6371000.0;

    // ================= 批改 =================
    /** 学生作答送入大模型前的截断长度 */
    public static final int LLM_ANSWER_MAX_CHARS = 3000;
    /** 评语最大长度 */
    public static final int LLM_COMMENT_MAX_CHARS = 500;

    // ================= 班级码 =================
    /** 班级码字符集：去除易混淆的 0/O/1/I/L */
    public static final String CLASS_CODE_CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    public static final int CLASS_CODE_LENGTH = 6;
}
