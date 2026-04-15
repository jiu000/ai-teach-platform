package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.RolePermission;
import com.teach.teach.mapper.RolePermissionMapper;
import com.teach.teach.service.RolePermissionService;
import org.springframework.stereotype.Service;

/**
 * 角色权限关联 Service 实现类
 */
@Service
public class RolePermissionServiceImpl extends ServiceImpl<RolePermissionMapper, RolePermission> implements RolePermissionService {
}
