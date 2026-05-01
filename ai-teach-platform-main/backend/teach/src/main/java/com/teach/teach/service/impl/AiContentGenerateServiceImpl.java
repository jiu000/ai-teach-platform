package com.teach.teach.service.impl;

import com.teach.teach.service.AiContentGenerateService;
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
public class AiContentGenerateServiceImpl implements AiContentGenerateService {
    private final ChatClient.Builder chatClientBuilder;

    private static final String ARTICLE_GENERATE_PROMPT = """
            你是一个教育平台的文章生成助手。请根据用户的要求生成一篇教育类文章。

            生成规则：
            1. 文章应当具有教育意义，内容准确、结构清晰
            2. 文章要有深度，不少于500字
            3. 自动生成合适的标题、摘要和标签

            【最高优先级】Markdown 格式规范（必须严格遵守，违反等于错误）：
            - 标题符号 # 后面必须有一个空格再写文字。正确："# 标题"、"## 二级标题"、"### 三级标题"。错误："#标题"、"##二级标题"
            - 列表符号 - 或 * 后面必须有一个空格再写文字。正确："- 列表项"。错误："-列表项"
            - 有序列表数字后面必须有一个空格。正确："1. 第一项"。错误："1.第一项"
            - 每个标题前后各空一行

            你必须严格按照以下 JSON 格式返回，不要输出任何其他内容：
            {
              "title": "文章标题",
              "summary": "文章摘要（100字以内）",
              "content": "文章正文内容（Markdown格式）",
              "tags": ["标签1", "标签2", "标签3"]
            }

            【数学公式规范】（最高优先级，必须严格遵守）：
            - 每一个数学符号、变量、公式都必须用 $ 或 $$ 包裹，没有例外
            - 行内公式用 $...$，独立公式块用 $$...$$
            - 乘号用 \\times 且前后加空格：$n \\times n$
            - 绝对禁止把数学内容写成纯文本！错误：n*n、A^T=A、lambda
            - 即使单个变量也必须包裹：$A$、$v$、$n$
            - LaTeX 命令与后续字母之间必须有空格：$\\alpha x$（正确）、$\\alphax$（错误）
            - 【JSON 中的反斜杠规则】因为输出是 JSON 字符串，所以 LaTeX 的反斜杠 \\ 在 JSON 中必须写成 \\\\。
              content 字段内的正确写法示例：
              "$\\\\lambda$"、"$\\\\frac{1}{2}$"、"$\\\\times$"、"$n \\\\times n$"
              "$\\\\begin{pmatrix} a & b \\\\\\\\ c & d \\\\end{pmatrix}$"
              矩阵换行符 \\\\ 在 JSON 中写成 \\\\\\\\

            重要：只返回 JSON，不要有任何其他文字。确保 JSON 格式正确，字符串中的换行使用 \\n 转义。
            """;

    private static final String QUESTION_GENERATE_PROMPT = """
            你是一个教育平台的题目生成助手。请根据用户的要求生成一道练习题。

            生成规则：
            1. 题目应当具有教育意义，内容准确
            2. 根据用户要求确定题型（SINGLE单选/MULTIPLE多选/FILL填空/ESSAY问答）
            3. 如果是选择题，必须提供选项（至少4个）
            4. 必须提供参考答案和解析
            5. 根据内容合理设置难度（EASY/MEDIUM/HARD/VERY_HARD）

            你必须严格按照以下 JSON 格式返回，不要输出任何其他内容：
            {
              "title": "题目标题（简短概括）",
              "content": "题目详细内容",
              "questionType": "SINGLE",
              "options": ["选项A的内容", "选项B的内容", "选项C的内容", "选项D的内容"],
              "answer": "正确答案（选择题写选项字母如A，多选用逗号分隔如A,B,C；填空题和问答题写具体答案）",
              "analysis": "题目解析",
              "difficulty": "MEDIUM"
            }

            注意：
            - 如果题型是填空题(FILL)或问答题(ESSAY)，options 设为空数组 []
            - 选择题的 answer 用大写字母表示，如 "A" 或 "A,B"
            - 只返回 JSON，不要有任何其他文字
            - 确保 JSON 格式正确，字符串中的换行使用 \\n 转义
            - 数学公式必须用 $ 包裹，JSON 中反斜杠双写为 \\\\
              示例："$\\\\lambda$"、"$\\\\frac{1}{2}$"、"$n \\\\times n$"
              矩阵换行 \\\\ 在 JSON 中写成 \\\\\\\\
            - LaTeX 命令与后续字母之间必须有空格："$\\\\alpha x$"（正确）、"$\\\\alphax$"（错误）
            """;

    @Override
    public SseEmitter generateArticle(String requirement) {
        log.info("[AiContentGenerate] 开始生成文章, 要求: {}", requirement);
        return doGenerate(ARTICLE_GENERATE_PROMPT, requirement, "文章");
    }

    @Override
    public SseEmitter generateQuestion(String requirement) {
        log.info("[AiContentGenerate] 开始生成题目, 要求: {}", requirement);
        return doGenerate(QUESTION_GENERATE_PROMPT, requirement, "题目");
    }

    private SseEmitter doGenerate(String systemPrompt, String userRequirement, String type) {
        SseEmitter emitter = new SseEmitter(120_000L);

        ChatClient chatClient = chatClientBuilder.build();
        Prompt prompt = new Prompt(List.of(
                new SystemMessage(systemPrompt),
                new UserMessage(userRequirement)
        ));

        try {
            Flux<String> flux = chatClient.prompt(prompt)
                    .stream()
                    .content();

            flux.subscribe(
                    token -> {
                        try {
                            emitter.send(SseEmitter.event().data(token));
                        } catch (IOException e) {
                            log.warn("[AiContentGenerate] SSE 发送失败: {}", e.getMessage());
                            emitter.completeWithError(e);
                        }
                    },
                    error -> {
                        log.error("[AiContentGenerate] AI {}生成异常: {}", type, error.getMessage(), error);
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("error")
                                    .data("AI 服务暂时不可用，请稍后重试"));
                        } catch (IOException e) {
                            log.warn("[AiContentGenerate] 错误事件发送失败");
                        }
                        emitter.complete();
                    },
                    () -> {
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("done")
                                    .data("[DONE]"));
                        } catch (IOException e) {
                            log.warn("[AiContentGenerate] 完成事件发送失败");
                        }
                        emitter.complete();
                    }
            );
        } catch (Exception e) {
            log.error("[AiContentGenerate] 创建流式请求失败: {}", e.getMessage(), e);
            emitter.completeWithError(e);
        }

        return emitter;
    }
}
