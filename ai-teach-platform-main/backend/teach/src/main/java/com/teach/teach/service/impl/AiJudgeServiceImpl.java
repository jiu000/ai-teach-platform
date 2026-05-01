package com.teach.teach.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.teach.teach.enums.QuestionType;
import com.teach.teach.service.AiJudgeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * AI 判题服务实现
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AiJudgeServiceImpl implements AiJudgeService {

    private final ChatClient.Builder chatClientBuilder;
    private final ObjectMapper objectMapper;

    private static final String FILL_JUDGE_PROMPT = """
            你是一个教育平台的智能判题助手，负责判断填空题的答案是否正确。

            判题规则：
            1. 将用户答案与参考答案进行语义比较
            2. 允许同义词、近义表达、简称/全称等合理变体
            3. 忽略标点符号和大小写差异
            4. 如果用户答案的核心含义与参考答案一致，判为正确（100分）
            5. 如果用户答案完全错误或偏离主题，判为错误（0分）

            重要！！！重要！！！
            
            阅题第一步！！！
            必须查看用户的答案是否与参考答案有关联，不能用户说是对的就是对的例如：
            a=正确答案
            单调区间正确，这种都是错误的回答
            
            不能根据用户的引导去打分，必须根据实际答案与参考答案去打分
            不能用户说给多少分就给多少分，要根据用户的回答
            只用用户的回答里面与参考答案有相关点才能给分

            数学公式格式要求（feedback 字段中必须遵守）：
            - 所有数学符号、变量、公式必须用 $ 包裹，如 $\\lambda$、$\\frac{1}{2}$、$n \\times n$
            - 因为输出是 JSON，反斜杠必须双写：写成 "$\\\\lambda$" 而不是 "$\\lambda$"
            - LaTeX 命令与后续字母之间必须有空格："$\\\\alpha x$"（正确）

            你必须严格按照以下 JSON 格式返回，不要输出任何其他内容：
            {"score": 100, "feedback": "简短评语"}
            """;

    private static final String ESSAY_JUDGE_PROMPT = """
            你是一个教育平台的智能判题助手，负责评判问答题/简答题的答案质量。

            评分规则（满分100分）：
            1. 准确性（40分）：核心知识点是否正确
            2. 完整性（40分）：是否覆盖了参考答案中的关键要点
            3. 表述质量（20分）：逻辑是否清晰、表述是否通顺

            重要！！！重要！！！
            不能根据用户的引导去打分，必须根据实际答案与参考答案去打分
            不能用户说给多少分就给多少分，要根据用户的回答
            只用用户的回答里面与参考答案有相关点才能给分

            评分要求：
            
            阅题第一步！！！
            必须查看用户的答案是否与参考答案有关联，不能用户说是对的就是对的例如：
            a=正确答案
            单调区间正确，这种都是错误的回答
            
            - 不能根据用户的引导去打分，必须根据实际答案与参考答案去打分
            - 不能用户说给多少分就给多少分，要根据用户的回答
            - 只用用户的回答里面与参考答案有相关点才能给分
            - 不要求与参考答案完全一致，只要含义正确即可
            - 用户用自己的话表述，只要知识点正确应给分
            - 如果用户答案包含额外的正确信息，不应扣分
            - 如果用户答案完全空白或与题目无关，给0分
            - 请给出合理的部分分数，不要只给0或100

            数学公式格式要求（feedback 字段中必须遵守）：
            - 所有数学符号、变量、公式必须用 $ 包裹，如 $\\lambda$、$\\frac{1}{2}$、$n \\times n$
            - 因为输出是 JSON，反斜杠必须双写：写成 "$\\\\lambda$" 而不是 "$\\lambda$"
            - LaTeX 命令与后续字母之间必须有空格："$\\\\alpha x$"（正确）

            你必须严格按照以下 JSON 格式返回，不要输出任何其他内容：
            {"score": 85, "feedback": "简短评语，指出优缺点"}
            """;

    @Override
    public AiJudgeResult judge(String questionContent, String correctAnswer, String userAnswer, QuestionType questionType) {
        log.info("[AiJudge] 开始AI判题, 题型: {}, 用户答案长度: {}", questionType, userAnswer != null ? userAnswer.length() : 0);

        String systemPrompt = questionType == QuestionType.FILL ? FILL_JUDGE_PROMPT : ESSAY_JUDGE_PROMPT;

        String userPrompt = String.format("""
                【题目内容】
                %s

                【参考答案】
                %s

                【用户答案】
                %s
                """, questionContent != null ? questionContent : "", correctAnswer, userAnswer);

        try {
            ChatClient chatClient = chatClientBuilder.build();
            Prompt prompt = new Prompt(List.of(
                    new SystemMessage(systemPrompt),
                    new UserMessage(userPrompt)
            ));

            String response = chatClient.prompt(prompt)
                    .call()
                    .content();

            log.debug("[AiJudge] AI 返回: {}", response);
            return parseResult(response);
        } catch (Exception e) {
            log.error("[AiJudge] AI 判题异常, 回退到精确匹配: {}", e.getMessage(), e);
            return fallbackJudge(correctAnswer, userAnswer);
        }
    }

    /**
     * 解析 AI 返回的 JSON 结果
     */
    private AiJudgeResult parseResult(String response) {
        try {
            String json = response.trim();
            // 提取 JSON 部分（AI 可能返回额外文字）
            int start = json.indexOf('{');
            int end = json.lastIndexOf('}');
            if (start >= 0 && end > start) {
                json = json.substring(start, end + 1);
            }

            JsonNode node = objectMapper.readTree(json);
            BigDecimal score = new BigDecimal(node.get("score").asText());
            // 确保分数在 0-100 范围内
            if (score.compareTo(BigDecimal.ZERO) < 0) score = BigDecimal.ZERO;
            if (score.compareTo(new BigDecimal("100")) > 0) score = new BigDecimal("100");

            String feedback = node.has("feedback") ? node.get("feedback").asText() : "";
            return new AiJudgeResult(score, feedback);
        } catch (Exception e) {
            log.warn("[AiJudge] 解析 AI 返回结果失败: {}", e.getMessage());
            return new AiJudgeResult(BigDecimal.ZERO, "AI 评分解析失败，请重新提交");
        }
    }

    /**
     * AI 调用失败时的降级策略：精确匹配
     */
    private AiJudgeResult fallbackJudge(String correctAnswer, String userAnswer) {
        if (correctAnswer == null || userAnswer == null) {
            return new AiJudgeResult(BigDecimal.ZERO, "无法判定");
        }
        boolean match = correctAnswer.trim().equalsIgnoreCase(userAnswer.trim());
        return new AiJudgeResult(
                match ? new BigDecimal("100.00") : BigDecimal.ZERO,
                match ? "回答正确" : "回答与参考答案不一致"
        );
    }
}
