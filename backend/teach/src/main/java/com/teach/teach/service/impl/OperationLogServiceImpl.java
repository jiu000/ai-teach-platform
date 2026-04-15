package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.OperationLog;
import com.teach.teach.mapper.OperationLogMapper;
import com.teach.teach.service.OperationLogService;
import org.springframework.stereotype.Service;

/**
 * 系统操作日志 Service 实现类
 */
@Service
public class OperationLogServiceImpl extends ServiceImpl<OperationLogMapper, OperationLog> implements OperationLogService {
}
