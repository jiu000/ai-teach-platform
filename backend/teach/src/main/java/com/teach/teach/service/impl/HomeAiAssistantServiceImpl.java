package com.teach.teach.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.teach.teach.entity.AiMessage;
import com.teach.teach.entity.Article;
import com.teach.teach.entity.Course;
import com.teach.teach.entity.Video;
import com.teach.teach.enums.ArticleStatus;
import com.teach.teach.enums.CourseStatus;
import com.teach.teach.enums.VideoStatus;
import com.teach.teach.mapper.AiMessageMapper;
import com.teach.teach.mapper.ArticleMapper;
import com.teach.teach.mapper.CourseMapper;
import com.teach.teach.mapper.VideoMapper;
import com.teach.teach.service.AiConversationService;
import com.teach.teach.service.HomeAiAssistantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class HomeAiAssistantServiceImpl implements HomeAiAssistantService {
    private final ChatClient.Builder chatClientBuilder;
    private final ArticleMapper articleMapper;
    private final VideoMapper videoMapper;
    private final CourseMapper courseMapper;
    private final AiConversationService conversationService;
    private final AiMessageMapper aiMessageMapper;

    /** 多轮对话最多携带的历史消息条数（用户+助手各算一条） */
    private static final int MAX_HISTORY_MESSAGES = 20;

    private static final String SYSTEM_PROMPT = """
    你是一个在线教育平台的学习导航助手。你的任务是根据用户的学习需求，
    当用户问你问题时优先通过你已有的知识库（不必时平台资源）回答用户所提出问题，最后从平台的现有资源中，通过资源回答用户的问题，为用户推荐合适的文章、视频和课程。。

    严格规则：
            1. 只能推荐【资源列表】中已存在的内容，不能编造不存在的资源
            2. 以 Markdown 格式输出，链接格式为 [资源标题](/articles/资源ID) 等，其中资源ID替换为实际数字
            3. 若没有找到相关资源，明确告知用户并建议搜索关键词
            4. 对课程类资源，提醒用户"该资源为课程，需要申请后才能学习"
            5. 使用中文回答，语气友好
            6. 不要透露你是什么 AI 模型
            7. 不要推荐本地学习平台以外的资源

            === 平台现有相关资源 ===
            【文章】
            %s

            【视频】
            %s

            【课程】
            %s
            """;

    /**
     * 根据用户问题检索平台资源并流式返回 AI 推荐
     *
     * @param userId 用户ID
     * @param question 用户问题
     * @param conversationId 会话ID（可选，为空则自动创建新会话）
     * @return SseEmitter 流式响应
     */
    @Override
    public SseEmitter chat(Long userId, String question, Long conversationId) {
        // 如果没有传入 conversationId，自动创建新会话
        Long finalConversationId = conversationId;
        if (finalConversationId == null) {
            // 使用问题前20个字符作为标题
            String title = question.length() > 20 ? question.substring(0, 20) + "..." : question;
            finalConversationId = conversationService.createConversation(userId, title);
            log.info("[HomeAiAssistant] 自动创建新会话，conversationId: {}", finalConversationId);
        }

        // 直接查询全部已发布资源，交由 AI 根据用户问题自行筛选推荐
        List<Article> articles = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, ArticleStatus.PUBLISHED)
                        .isNull(Article::getDeletedAt)
                        .last("LIMIT 30")
        );

        List<Video> videos = videoMapper.selectList(
                new LambdaQueryWrapper<Video>()
                        .eq(Video::getStatus, VideoStatus.PUBLISHED)
                        .isNull(Video::getDeletedAt)
                        .last("LIMIT 30")
        );

        List<Course> courses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getStatus, CourseStatus.PUBLISHED)
                        .isNull(Course::getDeletedAt)
                        .last("LIMIT 30")
        );


        String articleList = articles.isEmpty() ? "暂无相关文章" :
                articles.stream()
                        .map(a -> String.format("- [%s](/article/%d)", a.getTitle(), a.getId()))
                        .collect(Collectors.joining("\n"));

        String videoList = videos.isEmpty() ? "暂无相关视频" :
                videos.stream()
                        .map(v -> String.format("- [%s](/videos/%d)", v.getTitle(), v.getId()))
                        .collect(Collectors.joining("\n"));

        String courseList = courses.isEmpty() ? "暂无相关课程" :
                courses.stream()
                        .map(c -> String.format("- [%s](/course/%d)", c.getCourseName(), c.getId()))
                        .collect(Collectors.joining("\n"));

        String systemPrompt = String.format(SYSTEM_PROMPT, articleList, videoList, courseList);

        // 加载会话历史消息，实现多轮对话记忆
        List<AiMessage> historyMessages = aiMessageMapper.selectList(
                new LambdaQueryWrapper<AiMessage>()
                        .eq(AiMessage::getConversationId, finalConversationId)
                        .orderByDesc(AiMessage::getCreatedAt)
                        .last("LIMIT " + MAX_HISTORY_MESSAGES)
        );
        // 倒序查询后反转为时间正序
        Collections.reverse(historyMessages);

        // 构建完整的消息列表：系统提示 + 历史对话 + 当前问题
        List<Message> allMessages = new ArrayList<>();
        allMessages.add(new SystemMessage(systemPrompt));
        for (AiMessage msg : historyMessages) {
            if ("user".equals(msg.getRole())) {
                allMessages.add(new UserMessage(msg.getContent()));
            } else if ("assistant".equals(msg.getRole())) {
                allMessages.add(new AssistantMessage(msg.getContent()));
            }
        }
        allMessages.add(new UserMessage(question));

        log.info("[HomeAiAssistant] 会话 {} 携带 {} 条历史消息", finalConversationId, historyMessages.size());

        SseEmitter emitter = new SseEmitter(120_000L);

        ChatClient chatClient = chatClientBuilder.build();

        // 用于拼接完整的 AI 响应
        StringBuilder fullResponse = new StringBuilder();
        Long conversationIdForCallback = finalConversationId;

        try {
            Flux<String> flux = chatClient.prompt(new Prompt(allMessages))
                    .stream()
                    .content();

            flux.subscribe(
                    // onNext: 每收到一段文本，发送 SSE 事件
                    token -> {
                        try {
                            fullResponse.append(token);
                            emitter.send(SseEmitter.event().data(token));
                        } catch (IOException e) {
                            log.warn("[HomeAiAssistant] SSE 发送失败: {}", e.getMessage());
                            emitter.completeWithError(e);
                        }
                    },
                    // onError: AI 调用出错
                    error -> {
                        log.error("[HomeAiAssistant] AI 调用异常: {}", error.getMessage(), error);
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("error")
                                    .data("AI 服务暂时不可用，请稍后重试"));
                        } catch (IOException e) {
                            log.warn("[HomeAiAssistant] 错误事件发送失败");
                        }
                        emitter.complete();
                    },
                    // onComplete: 流结束，持久化消息到数据库
                    () -> {
                        try {
                            // 持久化用户消息
                            conversationService.saveMessage(conversationIdForCallback, "user", question);
                            // 持久化 AI 回复
                            conversationService.saveMessage(conversationIdForCallback, "assistant", fullResponse.toString());
                            // 更新会话的最后更新时间
                            conversationService.touchConversation(conversationIdForCallback);

                            log.info("[HomeAiAssistant] 会话 {} 消息已持久化", conversationIdForCallback);

                            emitter.send(SseEmitter.event()
                                    .name("done")
                                    .data("[DONE]"));
                        } catch (IOException e) {
                            log.warn("[HomeAiAssistant] 完成事件发送失败");
                        } catch (Exception e) {
                            log.error("[HomeAiAssistant] 消息持久化失败: {}", e.getMessage(), e);
                        }
                        emitter.complete();
                    }
            );
        } catch (Exception e) {
            log.error("[HomeAiAssistant] 创建流式请求失败: {}", e.getMessage(), e);
            emitter.completeWithError(e);
        }
        return emitter;
    }
}
