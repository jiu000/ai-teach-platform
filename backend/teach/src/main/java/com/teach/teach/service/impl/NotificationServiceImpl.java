package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.dto.NotificationDTO;
import com.teach.teach.dto.NotificationEventDTO;
import com.teach.teach.dto.VO.NotificationVO;
import com.teach.teach.entity.Notification;
import com.teach.teach.entity.NotificationUser;
import com.teach.teach.entity.User;
import com.teach.teach.enums.NotificationBizType;
import com.teach.teach.enums.NotificationLevel;
import com.teach.teach.enums.NotificationTargetType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.NotificationMapper;
import com.teach.teach.mapper.NotificationUserMapper;
import com.teach.teach.mapper.UserMapper;
import com.teach.teach.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<NotificationUserMapper, NotificationUser> implements NotificationService {
    private static final String LOG_PREFIX = "[站内信] ";

    private final NotificationMapper notificationMapper;
    private final NotificationUserMapper notificationUserMapper;
    private final UserMapper userMapper;


    /**
     * 根据 MQ 事件创建站内信并分发给目标用户
     *
     * @param event 站内信事件
     */
    @Override
    public void createNotificationFromEvent(NotificationEventDTO event) {

        Notification notification = Notification.builder()
                .bizType(NotificationBizType.fromCode(event.bizType()))
                .title(event.title())
                .content(event.content())
                .level(NotificationLevel.fromCode(event.level()))
                .senderId(event.senderId())
                .targetType(NotificationTargetType.fromCode(event.targetType()))
                .bizId(event.bizId())
                .bizStatus(event.bizStatus())
                .actionUrl(event.actionUrl())
                .extraJson(event.extraJson())
                .build();
        notificationMapper.insert(notification);
        List<Long> targetUserIds = resolveTargetUserIds(event);
        if(targetUserIds.isEmpty()){
            log.warn("{}站内信接收人为空: bizType={}, title={}",
                    LOG_PREFIX, event.bizType(), event.title());
            return;
        }
        for (Long userId : targetUserIds) {
            NotificationUser notificationUser = NotificationUser.builder()
                    .notificationId(notification.getId())
                    .userId(userId)
                    .isRead(false)
                    .isDeleted(false)
                    .build();
            notificationUserMapper.insert(notificationUser);
        }
        log.info("{}站内信创建成功: bizType={}, title={}, 接收人数={}",
                LOG_PREFIX, event.bizType(), event.title(), targetUserIds.size());

    }

    /**
     * 解析目标用户ID列表
     */
    private List<Long> resolveTargetUserIds(NotificationEventDTO event) {
        List<Long> result = new ArrayList<>();

        if ("USER".equals(event.targetType())) {
            if (event.targetUserId() != null) {
                result.add(event.targetUserId());
            }
            if (event.targetUserIds() != null && !event.targetUserIds().isEmpty()) {
                result.addAll(event.targetUserIds());
            }
            return result;
        }

        if ("ROLE".equals(event.targetType())) {
            List<User> users = userMapper.selectList(
                    new LambdaQueryWrapper<User>()
                            .eq(User::getUserType, event.targetRoleCode())
                            .isNull(User::getDeletedAt)
            );
            for (User user : users) {
                result.add(user.getId());
            }
            return result;
        }

        if ("ALL".equals(event.targetType())) {
            List<User> users = userMapper.selectList(
                    new LambdaQueryWrapper<User>()
                            .isNull(User::getDeletedAt)
            );
            for (User user : users) {
                result.add(user.getId());
            }
        }

        return result;
    }


    /**
     * 分页查询用户站内信列表
     *
     * @param userId   用户ID
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @Override
    public IPage<NotificationVO> getMyNotificationPage(Long userId, NotificationDTO.NotificationQueryDTO queryDTO) {
        long current = queryDTO.current() == null ? 1L : queryDTO.current();
        long size = queryDTO.size() == null ? 10L : queryDTO.size();
        LambdaQueryWrapper<NotificationUser> notificationUserLambdaQueryWrapper = new LambdaQueryWrapper<NotificationUser>()
                .eq(NotificationUser::getUserId, userId)
                .eq(NotificationUser::getIsDeleted, false)
                .orderByDesc(NotificationUser::getCreatedAt);

        if(queryDTO.isRead()!=null){
            notificationUserLambdaQueryWrapper.eq(NotificationUser::getIsRead,queryDTO.isRead()==1);
        }
        Page<NotificationUser> nuPage = notificationUserMapper.selectPage(new Page<>(current, size), notificationUserLambdaQueryWrapper);

        Page<NotificationVO> voPage = new Page<>(current, size, nuPage.getTotal());
        List<NotificationVO> voList = new ArrayList<>();

        for (NotificationUser nu : nuPage.getRecords()) {
            Notification n = notificationMapper.selectById(nu.getNotificationId());
            if (n == null) {
                continue;
            }

            // 按 bizType 过滤
            if (queryDTO.bizType() != null && !queryDTO.bizType().isEmpty()) {
                if (n.getBizType() == null || !n.getBizType().getCode().equals(queryDTO.bizType())) {
                    continue;
                }
            }

            NotificationVO vo = new NotificationVO();
            vo.setId(nu.getId());
            vo.setNotificationId(n.getId());
            vo.setTitle(n.getTitle());
            vo.setContent(n.getContent());
            vo.setLevel(n.getLevel() != null ? n.getLevel().getCode() : null);
            vo.setBizType(n.getBizType() != null ? n.getBizType().getCode() : null);
            vo.setBizId(n.getBizId());
            vo.setBizStatus(n.getBizStatus());
            vo.setActionUrl(n.getActionUrl());
            vo.setIsRead(nu.getIsRead());
            vo.setReadAt(nu.getReadAt());
            vo.setCreatedAt(nu.getCreatedAt());
            voList.add(vo);
        }

        voPage.setRecords(voList);
        return voPage;
    }

    /**
     * 统计用户未读站内信数量
     *
     * @param userId 用户ID
     * @return 未读数量
     */
    @Override
    public Long countMyUnread(Long userId) {
        return notificationUserMapper.selectCount(
                new LambdaQueryWrapper<NotificationUser>()
                        .eq(NotificationUser::getUserId, userId)
                        .eq(NotificationUser::getIsDeleted, false)
                        .eq(NotificationUser::getIsRead, false)
        );
    }

    /**
     * 标记单条站内信为已读
     *
     * @param userId             用户ID
     * @param notificationUserId 收件箱记录ID
     */
    @Override
    public void markAsRead(Long userId, Long notificationUserId) {
        NotificationUser notificationUser = notificationUserMapper.selectById(notificationUserId);
        if (notificationUser == null || Boolean.TRUE.equals(notificationUser.getIsDeleted())) {
            throw new BusinessException(RC.NOTIFICATION_NOT_FOUND);
        }
        if (!notificationUser.getUserId().equals(userId)) {
            throw new BusinessException(RC.NOTIFICATION_ACCESS_DENIED);
        }
        if (Boolean.TRUE.equals(notificationUser.getIsRead())) {
            return;
        }

        NotificationUser update = new NotificationUser();
        update.setId(notificationUserId);
        update.setIsRead(true);
        update.setReadAt(LocalDateTime.now());
        notificationUserMapper.updateById(update);
    }

    /**
     * 标记用户所有站内信为已读
     *
     * @param userId 用户ID
     */
    @Override
    public void markAllAsRead(Long userId) {
        notificationUserMapper.update(
                null,
                new LambdaUpdateWrapper<NotificationUser>()
                        .eq(NotificationUser::getUserId, userId)
                        .eq(NotificationUser::getIsDeleted, false)
                        .eq(NotificationUser::getIsRead, false)
                        .set(NotificationUser::getIsRead, true)
                        .set(NotificationUser::getReadAt, LocalDateTime.now())
        );
    }

    /**
     * 删除用户单条站内信
     *
     * @param userId             用户ID
     * @param notificationUserId 收件箱记录ID
     */
    @Override
    public void deleteMyNotification(Long userId, Long notificationUserId) {
        NotificationUser notificationUser = notificationUserMapper.selectById(notificationUserId);
        if (notificationUser == null || Boolean.TRUE.equals(notificationUser.getIsDeleted())) {
            throw new BusinessException(RC.NOTIFICATION_NOT_FOUND);
        }
        if (!notificationUser.getUserId().equals(userId)) {
            throw new BusinessException(RC.NOTIFICATION_ACCESS_DENIED);
        }

        NotificationUser update = new NotificationUser();
        update.setId(notificationUserId);
        update.setIsDeleted(true);
        update.setDeletedAt(LocalDateTime.now());
        notificationUserMapper.updateById(update);
    }
}
