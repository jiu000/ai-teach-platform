package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户信息 Mapper 接口
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据用户ID查询用户的所有权限代码
     * @param userId 用户ID
     * @return 权限代码列表
     */
    @Select("SELECT DISTINCT p.perm_code " +
            "FROM user_role ur " +
            "JOIN role r ON ur.role_id = r.id " +
            "JOIN role_permission rp ON r.id = rp.role_id " +
            "JOIN permission p ON rp.permission_id = p.id " +
            "WHERE ur.user_id = #{userId} " +
            "AND ur.deleted_at IS NULL " +
            "AND r.deleted_at IS NULL " +
            "AND rp.deleted_at IS NULL " +
            "AND p.deleted_at IS NULL")
    List<String> selectUserPermissions(@Param("userId") Long userId);
}
