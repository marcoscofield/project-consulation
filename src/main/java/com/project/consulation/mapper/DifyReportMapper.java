package com.project.consulation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.project.consulation.domain.entity.DifyReport;
import org.apache.ibatis.annotations.Mapper;

/**
 * Dify 每轮报告保存 Mapper。
 */
@Mapper
public interface DifyReportMapper extends BaseMapper<DifyReport> {
}
