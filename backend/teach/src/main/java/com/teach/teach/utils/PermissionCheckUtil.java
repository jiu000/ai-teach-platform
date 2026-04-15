package com.teach.teach.utils;

import com.teach.teach.common.RC;
import com.teach.teach.entity.User;
import com.teach.teach.enums.UserStatus;
import com.teach.teach.enums.UserType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.UserMapper;
import com.teach.teach.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class PermissionCheckUtil {
    private final UserService userService;

    /**
     * 检查当前用户是否有权限查看目标用户信息
     *
     * 权限规则：
     * 1. 超级管理员可以查看所有用户
     * 2. 管理员可以查看学生和教师，但不能查看其他管理员
     * 3. 教师可以查看学生，以及同校的教师
     * 4. 学生只能查看自己
     *
     * @param targetUserId 目标用户ID
     * @throws BusinessException 如果没有权限
     */
    public void checkViewUserPermission(Long targetUserId) {
        //1.获取当前用户
        String currentUsername = this.getCurrentUsername();
        User currentUser = userService.getUserFromCacheOrDb(currentUsername);
        //2.验证当前用户账户状态
        if (!currentUser.getStatus().equals(UserStatus.ACTIVE)) {
            log.warn("当前用户 {} 账户已被禁用，无法进行权限检查", currentUsername);
            throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
        }
        //3.获取目标用户
        User targetUser = userService.getUserByUserId(targetUserId);
        if (targetUser == null) {
            log.warn("目标用户ID不存在: {}", targetUserId);
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        //4.检查目标用户是否被删除
        if (targetUser.getDeletedAt() != null) {
            log.warn("目标用户已被删除: {}", targetUserId);
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        //5.递进式权限检查
        boolean hasPermission = this.checkPermissionByUserType(
                currentUser.getUserType(),
                targetUser.getUserType(),
                currentUser.getId(),
                targetUser.getId()
        );
        if(!hasPermission){
            log.warn("用户 {} (类型:{}) 无权限查看用户 {} (类型:{})",
                    currentUsername, currentUser.getUserType(),
                    targetUser.getId(), targetUser.getUserType());
            throw new BusinessException(RC.PERMISSION_DENIED);
        }
    }

    /**
     * 根据用户类型检查权限
     *
     * 核心规则：
     * 1. 高级等级可以查看所有低级等级的用户
     * 2. 同级等级上，仅可查看自己，不能查看其他人
     * 3. 低级等级无法查看任何高级等级的用户
     *
     * @param currentUserType 当前用户类型
     * @param targetUserType 目标用户类型
     * @param currentUserId 当前用户ID
     * @param targetUserId 目标用户ID
     * @return true 表示有权限，false 表示无权限
     */
    private boolean checkPermissionByUserType(
            UserType currentUserType,
            UserType targetUserType,
            Long currentUserId,
            Long targetUserId) {

        // 计算权限等级（数字越大权限越高）
        int currentLevel = this.getPermissionLevel(currentUserType);
        int targetLevel = this.getPermissionLevel(targetUserType);

        log.debug("权限等级对比：当前等级={}, 目标等级={}", currentLevel, targetLevel);

        // 规则1：高级可以查看所有低级
        if (currentLevel > targetLevel) {
            log.debug("高级等级可查看低级等级");
            return true;
        }

        // 规则2：同级上，仅可查看自己
        if (currentLevel == targetLevel) {
            boolean isSelf = currentUserId.equals(targetUserId);
            if (isSelf) {
                log.debug("同级等级可查看自己");
                return true;
            } else {
                log.debug("同级等级不可上下查看（无法查看他人）");
                return false;
            }
        }

        // 规则3：低级无法查看任何高级
        if (currentLevel < targetLevel) {
            log.debug("低级等级无法查看高级等级");
            return false;
        }

        // 未知情况
        log.warn("权限检查未知问题");
        return false;
    }

    /**
     * 计算用户类型对应的权限等级
     *
     * 权限等级化设计简化了权限判断逻辑：
     * - 不再需要同校检查逻辑
     * - 所有教师视为同一等级，互不可见
     * - 通过数值大小直接对比权限高低
     *
     * @param userType 用户类型
     * @return 权限等级（数字越大权限越高）
     */
    private int getPermissionLevel(UserType userType) {
        switch (userType) {
            case SUPER_ADMIN:
                return 4; // 最高等级
            case ADMIN:
                return 3;
            case TEACHER:
                return 2;
            case STUDENT:
                return 1; // 最低等级
            default:
                log.warn("未知的用户类型: {}", userType);
                return 0; // 无效
        }
    }

    /**
     * 获取当前认证用户的用户名
     *
     * @return 当前用户名
     * @throws BusinessException 如果无法获取当前用户
     */
    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            log.error("无法获取当前认证用户");
            throw new BusinessException(RC.UNAUTHORIZED);
        }

        String username = authentication.getName();
        if (username == null || username.isEmpty()) {
            log.error("当前用户名为空");
            throw new BusinessException(RC.UNAUTHORIZED);
        }

        return username;
    }
}
