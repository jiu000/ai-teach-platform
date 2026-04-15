package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.Role;
import com.teach.teach.mapper.RoleMapper;
import com.teach.teach.service.RoleService;
import org.springframework.stereotype.Service;

/**
 * 系统角色 Service 实现类
 */
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements RoleService {
}
