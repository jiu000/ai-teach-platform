package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.CodeReviewReport;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI代码批改报告 Mapper 接口
 */
@Mapper
public interface CodeReviewReportMapper extends BaseMapper<CodeReviewReport> {
}
