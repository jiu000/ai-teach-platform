package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.teach.teach.common.RC;
import com.teach.teach.entity.AiConversation;
import com.teach.teach.entity.AiMessage;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.AiConversationMapper;
import com.teach.teach.mapper.AiMessageMapper;
import com.teach.teach.service.AiConversationService;
import com.teach.teach.dto.VO.AiConversationVO;
import com.teach.teach.dto.VO.AiMessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiConversationServiceImpl implements AiConversationService {

    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;

    @Override
    public List<AiConversationVO> listConversations(Long userId) {
        List<AiConversation> list = conversationMapper.selectList(
                new LambdaQueryWrapper<AiConversation>()
                        .eq(AiConversation::getUserId, userId)
                        .orderByDesc(AiConversation::getUpdatedAt)
        );
        return list.stream().map(c -> {
            AiConversationVO vo = new AiConversationVO();
            BeanUtils.copyProperties(c, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Long createConversation(Long userId, String title) {
        AiConversation conv = new AiConversation();
        conv.setUserId(userId);
        conv.setTitle(title != null ? title : "新对话");
        conversationMapper.insert(conv);
        return conv.getId();
    }

    @Override
    public List<AiMessageVO> getMessages(Long userId, Long conversationId) {
        // 校验会话归属
        AiConversation conv = conversationMapper.selectById(conversationId);
        if (conv == null || conv.getDeletedAt() != null) {
            throw new BusinessException(RC.AI_CONVERSATION_NOT_FOUND);
        }
        if (!conv.getUserId().equals(userId)) {
            throw new BusinessException(RC.AI_CONVERSATION_ACCESS_DENIED);
        }

        List<AiMessage> messages = messageMapper.selectList(
                new LambdaQueryWrapper<AiMessage>()
                        .eq(AiMessage::getConversationId, conversationId)
                        .orderByAsc(AiMessage::getCreatedAt)
        );
        return messages.stream().map(m -> {
            AiMessageVO vo = new AiMessageVO();
            BeanUtils.copyProperties(m, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteConversation(Long userId, Long conversationId) {
        AiConversation conv = conversationMapper.selectById(conversationId);
        if (conv == null || conv.getDeletedAt() != null) {
            throw new BusinessException(RC.AI_CONVERSATION_NOT_FOUND);
        }
        if (!conv.getUserId().equals(userId)) {
            throw new BusinessException(RC.AI_CONVERSATION_ACCESS_DENIED);
        }
        conversationMapper.deleteById(conversationId); // MyBatis-Plus @TableLogic 软删除
    }

    @Override
    @Transactional
    public void updateTitle(Long userId, Long conversationId, String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new BusinessException(RC.AI_CONVERSATION_TITLE_INVALID);
        }

        AiConversation conv = conversationMapper.selectById(conversationId);
        if (conv == null || conv.getDeletedAt() != null) {
            throw new BusinessException(RC.AI_CONVERSATION_NOT_FOUND);
        }
        if (!conv.getUserId().equals(userId)) {
            throw new BusinessException(RC.AI_CONVERSATION_ACCESS_DENIED);
        }

        conv.setTitle(title);
        conversationMapper.updateById(conv);
    }

    @Override
    @Transactional
    public void saveMessage(Long conversationId, String role, String content) {
        AiMessage msg = new AiMessage();
        msg.setConversationId(conversationId);
        msg.setRole(role);
        msg.setContent(content);
        messageMapper.insert(msg);
    }

    @Override
    public void touchConversation(Long conversationId) {
        AiConversation conv = conversationMapper.selectById(conversationId);
        if (conv != null) {
            conv.setUpdatedAt(LocalDateTime.now());
            conversationMapper.updateById(conv);
        }
    }
}