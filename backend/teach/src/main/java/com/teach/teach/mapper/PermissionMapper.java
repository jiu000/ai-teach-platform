package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.Permission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统权限 Mapper 接口
 */
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {
}
