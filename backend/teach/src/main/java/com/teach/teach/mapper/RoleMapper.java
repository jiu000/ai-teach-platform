package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.Role;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统角色 Mapper 接口
 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {
}
