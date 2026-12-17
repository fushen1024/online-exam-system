package com.exam.mapper;

import com.exam.entity.SysConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统参数 Mapper（M1 归属）。
 */
public interface SysConfigMapper {

    SysConfig selectByKey(@Param("cfgKey") String cfgKey);

    List<SysConfig> selectAll();

    int updateValue(@Param("cfgKey") String cfgKey, @Param("cfgValue") String cfgValue);
}
