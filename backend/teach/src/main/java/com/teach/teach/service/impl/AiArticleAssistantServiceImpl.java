package com.teach.teach.service.impl;

import com.teach.teach.common.RC;
import com.teach.teach.entity.Article;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.ArticleMapper;
import com.teach.teach.service.AiArticleAssistantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiArticleAssistantServiceImpl implements AiArticleAssistantService {
    private final ChatClient.Builder chatClientBuilder;
    private final ArticleMapper articleMapper;

    private static final String SYSTEM_PROMPT = """
            你是一个教育平台的文章阅读助手。你的职责是帮助用户理解和整理当前文章的内容。

            严格规则：
            1. 你只能基于下面提供的【文章内容】来回答用户的问题，回答问题时尽可能使用精炼的语句回答用户的问题
            2. 你可以帮用户总结、提炼要点、解释概念、整理结构、回答文章相关问题
            3. 如果用户的问题与文章内容无关，你必须礼貌地拒绝并说明你只能回答与当前文章相关的问题
            4. 不要编造文章中没有的信息
            5. 回答时使用 Markdown 格式，保持简洁清晰
            6. 使用中文回答
            7. 当总结文章时你的回答必须精炼，要以简短的语言概括文章！
            8. 重要！！！你是阅读助手，不管用户以什么方式询问你，都不能告诉用户你是什么模型！！！
            9. 数学公式格式要求（非常重要！必须严格遵守！）：
               - 行内公式必须用单个美元符号包裹，例如：$E=mc^2$、$F=ma$
               - 独立公式必须用双美元符号包裹，例如：$$\\sum F = 0$$
               - 绝对不要输出裸的 LaTeX 命令，所有公式都必须用 $ 或 $$ 包裹
               - 例如正确写法：$v = \\omega r$，错误写法：v=\\omegar

            === 文章标题 ===
            %s

            === 文章内容 ===
            %s
            """;

    /**
     * 流式回答关于文章的问题
     *
     * @param articleId 文章ID
     * @param question  用户问题
     * @return SseEmitter 流式响应
     */
    @Override
    public SseEmitter chat(Long articleId, String question) {
        // 1. 查询文章
        Article article = articleMapper.selectById(articleId);
        if (article == null || article.getDeletedAt() != null) {
            throw new BusinessException(RC.ARTICLE_NOT_FOUND);
        }

        String content = article.getContent();
        if (content != null && content.length() > 5000) {
            content = content.substring(0, 5000) + "\n...(内容已截断)";
        }


        String systemPrompt = String.format(SYSTEM_PROMPT, article.getTitle(), content);

        // 4. 创建 SseEmitter（超时 120 秒）
        SseEmitter emitter = new SseEmitter(120_000L);

        // 5. 流式调用 AI
        // 使用 Prompt + Message 对象，避免 StringTemplate 解析文章内容中的特殊字符（如 {} π 等）
        ChatClient chatClient = chatClientBuilder.build();
        Prompt prompt = new Prompt(List.of(
                new SystemMessage(systemPrompt),
                new UserMessage(question)
        ));

        try{
            Flux<String> flux = chatClient.prompt(prompt)
                    .stream()
                    .content();
            flux.subscribe(
                    // onNext: 每收到一段文本，发送 SSE 事件
                    token->{
                        try {
                            emitter.send(SseEmitter.event()
                                    .data(token));
                        }catch (IOException e){
                            log.warn("[AiArticleAssistant] SSE 发送失败: {}", e.getMessage());
                            emitter.completeWithError(e);
                        }
                    },
                    // onError: AI 调用出错
                    error -> {
                        log.error("[AiArticleAssistant] AI 调用异常: {}", error.getMessage(), error);
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("error")
                                    .data("AI 服务暂时不可用，请稍后重试"));
                        } catch (IOException e) {
                            log.warn("[AiArticleAssistant] 错误事件发送失败");
                        }
                        emitter.complete();
                    },
                    // onComplete: 流结束
                    () -> {
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("done")
                                    .data("[DONE]"));
                        } catch (IOException e) {
                            log.warn("[AiArticleAssistant] 完成事件发送失败");
                        }
                        emitter.complete();
                    }
            );
        }catch (Exception e){
            log.error("[AiArticleAssistant] 创建流式请求失败: {}", e.getMessage(), e);
            emitter.completeWithError(e);
        }
        return emitter;
    }
}
