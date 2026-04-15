package com.teach.teach.service;

import com.teach.teach.dto.VO.AiConversationVO;
import com.teach.teach.dto.VO.AiMessageVO;
import com.teach.teach.entity.AiMessage;
import lombok.extern.java.Log;

import java.util.List;

public interface AiConversationService {

    //获取当前用户会话列表，时间倒序
    List <AiConversationVO> listConversations(Long userId);

    //创建新会话，返回会话ID
    Long createConversation(Long userId,String title);

    //获取会话下所有消息
    List<AiMessageVO> getMessages(Long userId, Long conversationId);

    //删除会话（软删除）
    void deleteConversation(Long userId,Long conversationId);

    //更新会话标题
    void updateTitle(Long userId,Long conversationId,String title);

    //保存一条消息到会话中
    void saveMessage(Long conversationId,String role,String content);

    //更新会话中的updateAt
    void touchConversation(Long conversationId);
}
