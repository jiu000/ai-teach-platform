package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.Permission;
import com.teach.teach.mapper.PermissionMapper;
import com.teach.teach.service.PermissionService;
import org.springframework.stereotype.Service;

/**
 * 系统权限 Service 实现类
 */
@Service
public class PermissionServiceImpl extends ServiceImpl<PermissionMapper, Permission> implements PermissionService {
}
