package com.teach.teach.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.ChangePasswordDTO;
import com.teach.teach.dto.UserDTO.UserInfoDTO;
import com.teach.teach.dto.UserDTO.UserUpdateDTO;
import com.teach.teach.entity.User;
import com.teach.teach.enums.UserType;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.dto.UserDTO.UserQueryDTO;

/**
 * 用户信息 Service 接口
 * 职责：封装用户核心业务逻辑（查询、更新、删除等）
 *
 * 注意：认证相关操作（如验证码发送、注册等）由 UserDetailsService 负责
 */
public interface UserService extends IService<User> {
    /**
     * 分页查询用户
     * @param queryDTO 查询参数
     * @return 用户分页数据
     */
    Page<UserInfoDTO> getPage(UserQueryDTO queryDTO);

    /**
     * 通过用户用户名获取用户信息 DTO
     * @param username
     * @return
     */
    UserInfoDTO getUserInfo(String username);;

    /**
     * 根据用户ID获取用户信息 DTO
     *
     * @param userId 用户ID
     * @return 用户信息 DTO
     * @throws IllegalArgumentException 用户不存在
     */
    UserInfoDTO getUserInfoById(Long userId);

    /**
     * 修改用户信息
     * 支持修改头像、昵称、手机号等非敏感信息
     *
     * @param dto 用户更新信息 DTO
     * @throws IllegalArgumentException 用户不存在或参数非法
     */
    void updateUserInfo(UserUpdateDTO dto);


    /**
     * 修改密码
     * 通过旧密码校验 + 新密码重复验证，确保修改密码操作的安全性
     *
     * @param username 用户名
     * @param changePasswordDTO 包含旧密码和新密码的 DTO
     * @throws IllegalArgumentException 旧密码错误或新密码不符合要求
     */
    void changePassword(String username, ChangePasswordDTO changePasswordDTO);

    /**
     * 记录用户最后登录时间和 IP
     * 用于审计和安全分析
     *
     * @param username 用户名
     * @param ipAddress 登录 IP 地址
     */
    void recordLastLogin(String username, String ipAddress);

    /**
     * 清除用户登录失败计数
     * 成功登录后调用此方法
     *
     * @param username 用户名
     */
    void clearLoginFailureCount(String username);

    /**
     * 检查用户账户状态
     * 验证账户是否被锁定、禁用等
     *
     * @param username 用户名
     * @throws IllegalArgumentException 账户被禁用或异常
     */
    void checkUserStatus(String username);

    /**
     * 检查密码是否过期
     * 根据 updatedAt 字段计算密码有效期
     *
     * @param username 用户名
     * @return true 表示密码已过期，false 表示仍在有效期内
     */
    boolean isPasswordExpired(String username);

    /**
     * 注销用户账户
     * 将用户标记为删除，不是真正物理删除
     *
     * @param username 用户名
     * @param operatorId 执行操作的用户ID（通常是管理员或用户本身）
     */
    void deactivateUser(String username, Long operatorId);


    /**
     * 根据邮箱获取用户信息
     *
     * @param email 邮箱地址
     * @return 用户实体
     * @throws IllegalArgumentException 用户不存在
     */
    User getUserByEmail(String email);

    /**
     * 检查用户名是否存在
     *
     * @param username 用户名
     * @return true 存在，false 不存在
     */
    boolean usernameExists(String username);

    /**
     * 检查邮箱是否存在
     *
     * @param email 邮箱地址
     * @return true 存在，false 不存在
     */
    boolean emailExists(String email);

    /**
     * 批量删除用户（逻辑删除）
     *
     * @param userIds 用户ID列表
     * @param operatorId 执行操作的用户ID
     */
    void deleteUsersByIds(java.util.List<Long> userIds, Long operatorId);


    /**
     * 清空用户在 Redis 中缓存的 Refresh Token
     * 用于登出操作
     *
     * @param username 用户名
     */
    void clearRefreshTokenFromRedis(String username);

    /**
     * 从 Redis 中获取用户信息缓存
     * 如果缓存不存在，则从数据库查询并缓存
     *
     * @param username 用户名
     * @return 用户实体
     */
    User getUserFromCacheOrDb(String username);

    /**
     * 根据用户id获取用户信息
     * @param userId
     * @return
     */
    User getUserByUserId(Long userId);

    /**
     * 删除单个用户（带权限检查）
     * 执行软删除：设置 deleted_at = 当前时间，deleted_by = 操作者ID
     *
     * 权限规则：
     * - 超级管理员可删除所有用户（除自己）
     * - 管理员可删除学生和教师，但不能互相删除
     * - 其他用户无权删除
     *
     * @param userId 目标用户ID
     * @param operatorId 操作者ID（当前登录用户）
     */
    void deleteUserWithPermissionCheck(Long userId, Long operatorId);

    /**
     * 禁用用户
     * @param userId
     * @param operatorId
     * @param reason
     */
    void disableUserWithPermissionCheck(Long userId, Long operatorId, String reason);

    /**
     * 启用用户
     * @param userId
     * @param operatorId
     */
    void enableUserWithPermissionCheck(Long userId, Long operatorId);

    /**
     * 修改用户职位（user_type）并同步角色关联
     *
     * 权限规则：
     * - 超级管理员可设定任何角色
     * - 管理员可将用户设定为 STUDENT 或 TEACHER
     * - 其他用户无权设定
     *
     * @param userId 目标用户ID
     * @param newUserType 新的用户类型
     * @param operatorId 操作者ID
     */
    void setUserTypeWithPermissionCheck(Long userId, UserType newUserType, Long operatorId);

    int getUserPermissionLevel(Long userId);

    boolean canOperateUser(Long operatorId, Long targetUserId);

}
