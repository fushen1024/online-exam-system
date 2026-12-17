package com.exam.entity;

import lombok.Data;

/**
 * 系统参数。表 sys_config。
 */
@Data
public class SysConfig {

    private Long id;
    private String cfgKey;
    private String cfgValue;
    private String remark;
}
