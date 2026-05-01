package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.CodeReviewReport;
import com.teach.teach.mapper.CodeReviewReportMapper;
import com.teach.teach.service.CodeReviewReportService;
import org.springframework.stereotype.Service;

/**
 * AI代码批改报告 Service 实现类
 */
@Service
public class CodeReviewReportServiceImpl extends ServiceImpl<CodeReviewReportMapper, CodeReviewReport> implements CodeReviewReportService {
}
