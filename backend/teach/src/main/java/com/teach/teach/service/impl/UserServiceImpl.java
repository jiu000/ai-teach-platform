package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.dto.ChangePasswordDTO;
import com.teach.teach.dto.UserDTO.UserInfoDTO;
import com.teach.teach.dto.UserDTO.UserUpdateDTO;
import com.teach.teach.entity.Role;
import com.teach.teach.entity.User;
import com.teach.teach.entity.UserRole;
import com.teach.teach.enums.UserStatus;
import com.teach.teach.enums.UserType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.RoleMapper;
import com.teach.teach.mapper.UserMapper;
import com.teach.teach.mapper.UserRoleMapper;
import com.teach.teach.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.dto.UserDTO.UserQueryDTO;
import org.springframework.util.StringUtils;

/**
 * 用户信息 Service 实现类
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserMapper userMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PasswordEncoder passwordEncoder;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;

    // Redis Key 前缀定义
    private static final String REDIS_USER_CACHE_PREFIX = "user:cache:";
    private static final String REDIS_REFRESH_TOKEN_PREFIX = "refresh_token:";
    private static final String REDIS_LOGIN_FAILURE_PREFIX = "login:failure:";

    // 缓存过期时间（24小时）
    private static final long USER_CACHE_EXPIRE_HOURS = 24;

    // 密码有效期（90天）
    private static final long PASSWORD_EXPIRE_DAYS = 90;

    // 登录失败次数阈值
    private static final int MAX_LOGIN_FAILURES = 5;

    @Override
    public Page<UserInfoDTO> getPage(UserQueryDTO queryDTO) {
        Page<User> page = new Page<>(queryDTO.getPage(), queryDTO.getSize());
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            String keyword = queryDTO.getKeyword();
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getRealName, keyword)
                    .or().like(User::getEmail, keyword));
        }
        
        // 按创建时间倒序
        wrapper.orderByDesc(User::getCreatedAt);
        
        Page<User> userPage = this.page(page, wrapper);
        
        // 转换为 DTO
        Page<UserInfoDTO> dtoPage = new Page<>();
        dtoPage.setCurrent(userPage.getCurrent());
        dtoPage.setSize(userPage.getSize());
        dtoPage.setTotal(userPage.getTotal());
        dtoPage.setRecords(userPage.getRecords().stream()
                .map(this::convertToUserInfoDTO)
                .toList());
        log.info("查询所有用户");
        return dtoPage;
    }

    /**
     * 通过用户用户名获取用户信息 DTO
     *
     * @param username
     * @return
     */
    @Override
    public UserInfoDTO getUserInfo(String username) {
        try {
            User user = getUserFromCacheOrDb(username);
            return convertToUserInfoDTO(user);
        } catch (BusinessException e) {
            // 业务异常直接抛出，由全局异常处理器处理
            throw e;
        } catch (Exception e) {
            log.error("获取用户信息异常: {}", e.getMessage());
            throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }

    private UserInfoDTO convertToUserInfoDTO(User user) {
        // 创建 DTO 对象
        UserInfoDTO dto = new UserInfoDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getPhone(),
                user.getRealName(),
                user.getAvatarUrl(),
                user.getUserType(),
                user.getStatus(),
                user.getLastLoginAt(),
                user.getLastLoginIp(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );

        return dto;
    }

    /**
     * 根据用户ID获取用户信息 DTO
     *
     * @param userId 用户ID
     * @return 用户信息 DTO
     * @throws IllegalArgumentException 用户不存在
     */
    @Override
    public UserInfoDTO getUserInfoById(Long userId) {
        User user = this.getById(userId);
        if (user == null || user.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        return convertToUserInfoDTO(user);
    }

    /**
     * 修改用户信息
     * 支持修改头像、昵称、手机号等非敏感信息
     *
     * @param dto 用户更新信息 DTO
     * @throws IllegalArgumentException 用户不存在或参数非法
     */
    @Override
    @Transactional
    public void updateUserInfo(UserUpdateDTO dto) {
        User user = this.getById(dto.id());
        if (user == null || user.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 只更新允许修改的字段
        if (dto.avatarUrl() != null) {
            user.setAvatarUrl(dto.avatarUrl());
        }
        if (dto.phone() != null) {
            user.setPhone(dto.phone());
        }
        if (dto.realName() != null) {
            user.setRealName(dto.realName());
        }
        // 更新数据库
        this.updateById(user);
        // 清除缓存，下次查询时会重新缓存
        clearUserCache(user.getUsername());
        log.info("用户 {} 信息已更新", user.getUsername());
    }

    /**
     * 修改密码
     * 通过旧密码校验 + 新密码重复验证，确保修改密码操作的安全性
     *
     * @param username          用户名
     * @param changePasswordDTO 包含旧密码和新密码的 DTO
     * @throws IllegalArgumentException 旧密码错误或新密码不符合要求
     */
    @Override
    @Transactional
    public void changePassword(String username, ChangePasswordDTO changePasswordDTO) {
        // 1. DTO 自定义验证
        try {
            changePasswordDTO.validate();
        } catch (IllegalArgumentException e) {
            // 参数验证失败 -> 转换为业务异常
            throw new BusinessException(RC.PARAM_ERROR.getCode(), e.getMessage());
        }

        // 2. 查询用户
        User user = getUserByUsername(username);

        // 3. 验证旧密码
        if (!passwordEncoder.matches(changePasswordDTO.oldPassword(), user.getPasswordHash())) {
            log.warn("用户 {} 输入的旧密码不正确", username);
            throw new BusinessException(RC.USER_CREDENTIALS_ERROR);
        }

        // 4. 更新密码
        String newPasswordHash = passwordEncoder.encode(changePasswordDTO.newPassword());
        user.setPasswordHash(newPasswordHash);
        user.setUpdatedAt(LocalDateTime.now());
        this.updateById(user);

        // 5. 清除所有相关缓存和令牌（强制重新登陆）
        clearUserCache(username);
        clearRefreshTokenFromRedis(username);

        log.info("用户 {} 密码已修改，已清除相关令牌", username);
    }

    /**
     * 记录用户最后登录时间和 IP
     * 用于审计和安全分析
     *
     * @param username  用户名
     * @param ipAddress 登录 IP 地址
     */
    @Override
    public void recordLastLogin(String username, String ipAddress) {
        User user = getUserByUsername(username);
        user.setLastLoginAt(LocalDateTime.now());
        user.setLastLoginIp(ipAddress);
        this.updateById(user);

        clearUserCache(username);

        log.info("用户 {} 登录记录已更新，IP: {}", username, ipAddress);
    }

    /**
     * 清除用户登录失败计数
     * 成功登录后调用此方法
     *
     * @param username 用户名
     */
    @Override
    public void clearLoginFailureCount(String username) {
        String failureKey = REDIS_LOGIN_FAILURE_PREFIX + username;
        redisTemplate.delete(failureKey);
        log.debug("用户 {} 登录失败计数已清除", username);
    }

    public void recordLoginFailure(String username) {
        String failureKey = REDIS_LOGIN_FAILURE_PREFIX + username;
        redisTemplate.opsForValue().increment(failureKey);
        redisTemplate.expire(failureKey, 30, TimeUnit.MINUTES);
        log.info("记录用户 {} 登录失败", username);
    }

    /**
     * 检查用户账户状态
     * 验证账户是否被锁定、禁用等
     *
     * @param username 用户名
     * @throws IllegalArgumentException 账户被禁用或异常
     */
    @Override
    public void checkUserStatus(String username) {
        User user = getUserByUsername(username);

        String failureKey = REDIS_LOGIN_FAILURE_PREFIX + username;
        Object failures = redisTemplate.opsForValue().get(failureKey);
        int failureCount = failures == null ? 0 : Integer.parseInt(failures.toString());

        if (failureCount >= MAX_LOGIN_FAILURES) {
            log.warn("用户 {} 登录失败次数过多，账户已锁定", username);
            throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
        }

        if (user.getStatus() != null) {
            switch (user.getStatus()) {
                case SUSPENDED:
                    throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
                case LOCKED:
                    throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
                case INACTIVE:
                    throw new BusinessException(RC.USER_PENDING_REVIEW);
                case ACTIVE:
                    break;
                default:
                    throw new BusinessException(RC.SYSTEM_ERROR);
            }
        }

        if (isPasswordExpired(username)) {
            log.warn("用户 {} 密码已过期", username);
            throw new BusinessException(RC.USER_CREDENTIALS_EXPIRED);
        }
    }

    /**
     * 检查密码是否过期
     * 根据 updatedAt 字段计算密码有效期
     *
     * @param username 用户名
     * @return true 表示密码已过期，false 表示仍在有效期内
     */
    @Override
    public boolean isPasswordExpired(String username) {
        User user = getUserByUsername(username);

        LocalDateTime updatedAt = user.getUpdatedAt();
        if (updatedAt == null) {
            return false;
        }

        LocalDateTime expiryTime = updatedAt.plus(PASSWORD_EXPIRE_DAYS, ChronoUnit.DAYS);
        boolean expired = LocalDateTime.now().isAfter(expiryTime);

        if (expired) {
            log.info("用户 {} 密码已过期（更新时间: {}，过期时间: {}）", username, updatedAt, expiryTime);
        }

        return expired;
    }

    /**
     * 注销用户账户
     * 将用户标记为删除，不是真正物理删除
     *
     * @param username   用户名
     * @param operatorId 执行操作的用户ID（通常是管理员或用户本身）
     */
    @Override
    @Transactional
    public void deactivateUser(String username, Long operatorId) {
        User user = getUserByUsername(username);
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, user.getId())
                .set(User::getDeletedAt, LocalDateTime.now())
                .set(User::getDeletedBy, operatorId);
        this.update(updateWrapper);
        clearUserCache(username);
        clearRefreshTokenFromRedis(username);

        log.info("用户 {} 已注销，操作者ID: {}", username, operatorId);
    }

    /**
     * 根据邮箱获取用户信息
     *
     * @param email 邮箱地址
     * @return 用户实体
     * @throws IllegalArgumentException 用户不存在
     */
    @Override
    public User getUserByEmail(String email) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getEmail, email)
                .isNull(User::getDeletedAt);

        User user = this.getOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        return user;
    }

    /**
     * 检查用户名是否存在
     *
     * @param username 用户名
     * @return true 存在，false 不存在
     */
    @Override
    public boolean usernameExists(String username) {
        try{
            LambdaQueryWrapper<User>queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(User::getUsername,username)
                    .isNull(User::getDeletedAt);
            return this.count(queryWrapper)>0;
        }catch (Exception e){
            log.error("检查用户名是否存在时出错: {}", e.getMessage());
            throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }

    /**
     * 检查邮箱是否存在
     *
     * @param email 邮箱地址
     * @return true 存在，false 不存在
     */
    @Override
    public boolean emailExists(String email) {
        try{
            LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(User::getEmail, email)
                    .isNull(User::getDeletedAt);
            return this.count(queryWrapper) > 0;
        }catch (Exception e){
            log.error("检查邮箱是否存在时出错: {}", e.getMessage());
            throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }

    /**
     * 批量删除用户（逻辑删除）
     *
     * @param userIds    用户ID列表
     * @param operatorId 执行操作的用户ID
     */
    @Override
    @Transactional
    public void deleteUsersByIds(List<Long> userIds, Long operatorId) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        for (Long userId : userIds) {
            User user = this.getById(userId);
            if (user != null && user.getDeletedAt() == null) {
                LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(User::getId, userId)
                        .set(User::getDeletedAt, now)
                        .set(User::getDeletedBy, operatorId);
                this.update(updateWrapper);
                clearUserCache(user.getUsername());
            }
        }

        log.info("批量删除用户，共 {} 个，操作者ID: {}", userIds.size(), operatorId);
    }

    /**
     * 清空用户在 Redis 中缓存的 Refresh Token
     * 用于登出操作
     *
     * @param username 用户名
     */
    @Override
    public void clearRefreshTokenFromRedis(String username) {
        String tokenKey = REDIS_REFRESH_TOKEN_PREFIX + username;
        redisTemplate.delete(tokenKey);
        log.debug("用户 {} 的 Refresh Token 已从 Redis 清除", username);
    }

    /**
     * 从 Redis 中获取用户信息缓存
     * 如果缓存不存在，则从数据库查询并缓存
     *
     * @param username 用户名
     * @return 用户实体
     */
    @Override
    public User getUserFromCacheOrDb(String username) {
        String cacheKey = REDIS_USER_CACHE_PREFIX + username;

        try {
            Object cachedUser = redisTemplate.opsForValue().get(cacheKey);
            if (cachedUser instanceof User) {
                log.debug("从 Redis 缓存获取用户信息: {}", username);
                return (User) cachedUser;
            }
        } catch (Exception e) {
            log.warn("从 Redis 获取用户缓存出错，将从数据库查询: {}", e.getMessage());
        }

        User user = getUserByUsername(username);

        try {
            redisTemplate.opsForValue().set(
                    cacheKey,
                    user,
                    USER_CACHE_EXPIRE_HOURS,
                    TimeUnit.HOURS
            );
            log.debug("用户信息已缓存到 Redis，过期时间: {} 小时", USER_CACHE_EXPIRE_HOURS);
        } catch (Exception e) {
            log.warn("缓存用户信息到 Redis 出错，但不影响业务: {}", e.getMessage());
        }

        return user;
    }

    private User getUserByUsername(String username) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username)
                .isNull(User::getDeletedAt);

        User user = this.getOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        return user;
    }
    public User getUserByUserId(Long userId) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getId,userId)
                .isNull(User::getDeletedAt);

        User user = this.getOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        return user;
    }

    /**
     * 权限等级映射
     */
    private int getPermissionLevel(UserType userType) {
        switch (userType) {
            case SUPER_ADMIN:
                return 4;
            case ADMIN:
                return 3;
            case TEACHER:
                return 2;
            case STUDENT:
                return 1;
            default:
                return 0;
        }
    }


    /**
     * 删除单个用户（带权限检查）
     * 执行软删除：设置 deleted_at = 当前时间，deleted_by = 操作者ID
     * <p>
     * 权限规则：
     * - 超级管理员可删除所有用户（除自己）
     * - 管理员可删除学生和教师，但不能互相删除
     * - 其他用户无权删除
     *
     * @param userId     目标用户ID
     * @param operatorId 操作者ID（当前登录用户）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUserWithPermissionCheck(Long userId, Long operatorId) {
        // 1. 参数校验
        if (userId == null || operatorId == null) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID或操作者ID不能为空");
        }

        if (userId.equals(operatorId)) {
            throw new BusinessException(RC.ERROR.getCode(), "无法删除自己");
        }

        // 2. 获取操作者
        User operator = this.getById(operatorId);
        if (operator == null || operator.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST.getCode(), "操作者账户不存在或已删除");
        }

        // 3. 获取目标用户
        User targetUser = this.getById(userId);
        if (targetUser == null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        if (targetUser.getDeletedAt() != null) {
            throw new BusinessException(RC.ERROR.getCode(), "目标用户已被删除");
        }

        // 4. 权限检查
        int operatorLevel = getPermissionLevel(operator.getUserType());
        int targetLevel = getPermissionLevel(targetUser.getUserType());

        boolean hasPermission = false;

        // 超级管理员可删除所有用户（除自己）
        if (operator.getUserType() == UserType.SUPER_ADMIN) {
            hasPermission = true;
        }
        // 管理员可删除学生和教师，但不能互相删除
        else if (operator.getUserType() == UserType.ADMIN) {
            if (targetUser.getUserType() == UserType.STUDENT ||
                    targetUser.getUserType() == UserType.TEACHER) {
                hasPermission = true;
            }
        }
        // 教师不能删除任何用户
        else if (operator.getUserType() == UserType.TEACHER) {
            // 教师无删除权限
            hasPermission = false;
        }

        if (!hasPermission) {
            log.warn("用户 {} (类型:{}) 尝试删除用户 {} (类型:{}), 但没有权限",
                    operatorId, operator.getUserType(),
                    userId, targetUser.getUserType());
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        // 5. 执行删除
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, userId)
                .set(User::getDeletedAt, LocalDateTime.now())
                .set(User::getDeletedBy, operatorId);
        this.update(updateWrapper);

        // 6. 清除缓存
        clearUserCache(targetUser.getUsername());
        clearRefreshTokenFromRedis(targetUser.getUsername());

        // 7. 记录日志
        log.info("用户 {} 已删除, 操作者: {}", userId, operatorId);
    }

    /**
     * 禁用用户
     *
     * @param userId
     * @param operatorId
     * @param reason
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableUserWithPermissionCheck(Long userId, Long operatorId, String reason) {
// 1. 参数校验
        if (userId == null || operatorId == null) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID或操作者ID不能为空");
        }

        if (userId.equals(operatorId)) {
            throw new BusinessException(RC.ERROR.getCode(), "无法禁用自己");
        }

        // 2. 获取操作者
        User operator = this.getById(operatorId);
        if (operator == null || operator.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST.getCode(), "操作者账户不存在或已删除");
        }

        // 3. 获取目标用户
        User targetUser = this.getById(userId);
        if (targetUser == null || targetUser.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 4. 检查目标用户是否已禁用
        if (targetUser.getStatus() == UserStatus.SUSPENDED) {
            throw new BusinessException(RC.ERROR.getCode(), "该用户已被禁用");
        }

        // 5. 权限检查（规则同删除用户）
        boolean hasPermission = false;

        if (operator.getUserType() == UserType.SUPER_ADMIN) {
            hasPermission = true;
        } else if (operator.getUserType() == UserType.ADMIN) {
            if (targetUser.getUserType() == UserType.STUDENT ||
                    targetUser.getUserType() == UserType.TEACHER) {
                hasPermission = true;
            }
        } else if (operator.getUserType() == UserType.TEACHER) {
            if (targetUser.getUserType() == UserType.STUDENT) {
                hasPermission = true;
            }
        }

        if (!hasPermission) {
            log.warn("用户 {} 无权禁用用户 {}", operatorId, userId);
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        // 6. 执行禁用
        targetUser.setStatus(UserStatus.SUSPENDED);
        this.updateById(targetUser);

        // 7. 清除缓存和令牌
        clearUserCache(targetUser.getUsername());
        clearRefreshTokenFromRedis(targetUser.getUsername());

        // 8. 记录日志
        log.info("用户 {} 已禁用, 操作者: {}, 原因: {}", userId, operatorId, reason);
    }

    /**
     * 启用用户
     *
     * @param userId
     * @param operatorId
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enableUserWithPermissionCheck(Long userId, Long operatorId) {
        // 1. 参数校验
        if (userId == null || operatorId == null) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID或操作者ID不能为空");
        }

        // 2. 获取操作者
        User operator = this.getById(operatorId);
        if (operator == null || operator.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST.getCode(), "操作者账户不存在或已删除");
        }

        // 3. 只有超级管理员和管理员可以启用用户
        if (operator.getUserType() != UserType.SUPER_ADMIN &&
                operator.getUserType() != UserType.ADMIN) {
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        // 4. 获取目标用户
        User targetUser = this.getById(userId);
        if (targetUser == null || targetUser.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 5. 检查目标用户是否已禁用
        if (targetUser.getStatus() != UserStatus.SUSPENDED) {
            throw new BusinessException(RC.ERROR.getCode(), "该用户未被禁用");
        }

        // 6. 执行启用
        targetUser.setStatus(UserStatus.ACTIVE);
        this.updateById(targetUser);

        // 7. 清除缓存
        clearUserCache(targetUser.getUsername());

        // 8. 记录日志
        log.info("用户 {} 已启用, 操作者: {}", userId, operatorId);
    }

    /**
     * 修改用户职位（user_type）并同步角色关联
     * <p>
     * 权限规则：
     * - 超级管理员可设定任何角色
     * - 管理员可将用户设定为 STUDENT 或 TEACHER
     * - 其他用户无权设定
     *
     * @param userId      目标用户ID
     * @param newUserType 新的用户类型
     * @param operatorId  操作者ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setUserTypeWithPermissionCheck(Long userId, UserType newUserType, Long operatorId) {
        // 1. 参数校验
        if (userId == null || newUserType == null || operatorId == null) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "参数不能为空");
        }

        // 2. 获取操作者
        User operator = this.getById(operatorId);
        if (operator == null || operator.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST.getCode(), "操作者账户不存在或已删除");
        }

        // 3. 权限检查：只有超级管理员可以设定管理员角色，管理员可以设定学生/教师
        if (operator.getUserType() == UserType.SUPER_ADMIN) {
            // 超级管理员可设定任何类型
        } else if (operator.getUserType() == UserType.ADMIN) {
            // 管理员只能设定学生或教师，不能设定管理员
            if (newUserType == UserType.ADMIN || newUserType == UserType.SUPER_ADMIN) {
                throw new BusinessException(RC.PERMISSION_DENIED.getCode(), "管理员无权设定管理员角色");
            }
        } else {
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        // 4. 获取目标用户
        User targetUser = this.getById(userId);
        if (targetUser == null || targetUser.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 5. 检查是否需要修改
        if (targetUser.getUserType() == newUserType) {
            throw new BusinessException(RC.ERROR.getCode(), "目标用户已是该职位类型");
        }

        // 6. 执行修改
        UserType oldUserType = targetUser.getUserType();
        targetUser.setUserType(newUserType);
        this.updateById(targetUser);

        // 7. 同步user_role表中的角色关联
        updateUserRoleAssociation(userId, newUserType, operatorId);

        // 8. 清除缓存
        clearUserCache(targetUser.getUsername());

        // 9. 记录日志
        log.info("用户 {} 职位已修改: {} -> {}, 操作者: {}",
                userId, oldUserType, newUserType, operatorId);
    }

    @Override
    public int getUserPermissionLevel(Long userId) {
        User user = this.getById(userId);
        if (user == null || user.getDeletedAt() != null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        return getPermissionLevel(user.getUserType());
    }

    @Override
    public boolean canOperateUser(Long operatorId, Long targetUserId) {
        try {
            // 自己不能操作自己
            if (operatorId.equals(targetUserId)) {
                return false;
            }

            User operator = this.getById(operatorId);
            User target = this.getById(targetUserId);

            if (operator == null || target == null) {
                return false;
            }

            int operatorLevel = getPermissionLevel(operator.getUserType());
            int targetLevel = getPermissionLevel(target.getUserType());

            // 权限规则：高级可以操作低级，同级不能互相操作
            return operatorLevel > targetLevel;
        } catch (Exception e) {
            log.error("权限检查异常: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 更新用户角色关联（辅助方法）
     */
    private void updateUserRoleAssociation(Long userId, UserType userType, Long operatorId) {
        // 1. 删除用户现有的所有角色关联
        LambdaQueryWrapper<UserRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserRole::getUserId, userId)
                .isNull(UserRole::getDeletedAt);
        userRoleMapper.delete(queryWrapper);

        // 2. 根据新的user_type添加对应的角色
        Role role = null;
        switch (userType) {
            case STUDENT:
                role = roleMapper.selectOne(
                        new LambdaQueryWrapper<Role>()
                                .eq(Role::getRoleCode, "ROLE_STUDENT")
                                .isNull(Role::getDeletedAt)
                );
                break;
            case TEACHER:
                role = roleMapper.selectOne(
                        new LambdaQueryWrapper<Role>()
                                .eq(Role::getRoleCode, "ROLE_TEACHER")
                                .isNull(Role::getDeletedAt)
                );
                break;
            case ADMIN:
                role = roleMapper.selectOne(
                        new LambdaQueryWrapper<Role>()
                                .eq(Role::getRoleCode, "ROLE_ADMIN")
                                .isNull(Role::getDeletedAt)
                );
                break;
            case SUPER_ADMIN:
                role = roleMapper.selectOne(
                        new LambdaQueryWrapper<Role>()
                                .eq(Role::getRoleCode, "ROLE_SUPER_ADMIN")
                                .isNull(Role::getDeletedAt)
                );
                break;
        }

        if (role != null) {
            UserRole userRole = new UserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(role.getId());
            userRole.setAssignedBy(operatorId);
            userRole.setAssignedAt(LocalDateTime.now());
            userRoleMapper.insert(userRole);
        }
    }


    private void clearUserCache(String username) {
        String cacheKey = REDIS_USER_CACHE_PREFIX + username;
        redisTemplate.delete(cacheKey);
        log.debug("用户 {} 的缓存已清除", username);
    }
}
