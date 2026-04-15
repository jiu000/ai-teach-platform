package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.UserRole;
import com.teach.teach.mapper.UserRoleMapper;
import com.teach.teach.service.UserRoleService;
import org.springframework.stereotype.Service;

/**
 * 用户角色关联 Service 实现类
 */
@Service
public class UserRoleServiceImpl extends ServiceImpl<UserRoleMapper, UserRole> implements UserRoleService {
}
