package com.exam.mapper;

import com.exam.entity.SysLoginLog;

/**
 * 登录日志 Mapper（M1 归属）。
 */
public interface SysLoginLogMapper {

    /** 记录一次登录尝试（成功 / 失败，账号不存在时 userId 为 NULL） */
    int insert(SysLoginLog log);
}
