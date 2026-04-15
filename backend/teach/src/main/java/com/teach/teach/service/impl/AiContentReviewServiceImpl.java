package com.teach.teach.service.impl;

import com.teach.teach.dto.AiReviewResult;
import com.teach.teach.service.AiContentReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
@Service
@Slf4j
@RequiredArgsConstructor
public class AiContentReviewServiceImpl implements AiContentReviewService {
    private final ChatClient.Builder chatClientBuilder;

    private static final String REVIEW_PROMPT = """
            你是一个教育平台的内容审核员。请审核以下文章内容是否适合在教育平台发布。

            审核标准：
            1. 不得包含反社会倾向的内容（煽动仇恨、歧视、极端思想等）
            2. 不得包含暴力倾向的内容（宣扬暴力、恐怖主义、自残自杀等）
            3. 不得传播错误信息（伪科学、虚假医疗信息、历史虚无主义等）
            4. 不得包含色情、赌博、毒品相关内容
            5. 不得包含违反法律法规的内容

            请严格按照以下 JSON 格式回复，不要输出任何其他内容：
            - 审核通过：{"passed": true}
            - 审核不通过：{"passed": false, "reason": "具体不通过的原因（简短描述）"}

            === 文章标题 ===
            %s

            === 文章内容 ===
            %s
            """;

    /**
     * 审核文章内容
     *
     * @param title   文章标题
     * @param content 文章内容
     * @return 审核结果
     */
    @Override
    public AiReviewResult reviewArticle(String title, String content) {
        log.info("[AiContentReview] 开始审核文章: {}", title);

        try {
            // 截取内容前 3000 字，避免 token 过长
            String truncatedContent = content.length() > 3000
                    ? content.substring(0, 3000) + "...(内容已截断)"
                    : content;

            String prompt = String.format(REVIEW_PROMPT, title, truncatedContent);

            ChatClient chatClient = chatClientBuilder.build();
            String response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            log.info("[AiContentReview] AI 审核响应: {}", response);

            return parseResponse(response);

        } catch (Exception e) {
            log.error("[AiContentReview] AI 审核异常: {}", e.getMessage(), e);
            // AI 服务异常时，默认放行（可根据策略调整为默认拒绝）
            return AiReviewResult.reject("暂时关闭发送文章功能，请稍后重试");
        }
    }

    /**
     * 解析 AI 返回的 JSON 结果
     */
    private AiReviewResult parseResponse(String response) {
        try {
            // 提取 JSON 部分（AI 可能返回额外文本）
            String json = response;
            int start = response.indexOf('{');
            int end = response.lastIndexOf('}');
            if (start >= 0 && end > start) {
                json = response.substring(start, end + 1);
            }

            // 简单解析 JSON
            if (json.contains("\"passed\"") && json.contains("true")) {
                return AiReviewResult.pass();
            } else if (json.contains("\"passed\"") && json.contains("false")) {
                // 提取 reason
                String reason = "文章内容不合规";
                int reasonStart = json.indexOf("\"reason\"");
                if (reasonStart >= 0) {
                    int valueStart = json.indexOf("\"", reasonStart + 10);
                    int valueEnd = json.indexOf("\"", valueStart + 1);
                    if (valueStart >= 0 && valueEnd > valueStart) {
                        reason = json.substring(valueStart + 1, valueEnd);
                    }
                }
                return AiReviewResult.reject(reason);
            }

            // 无法解析时默认通过
            log.warn("[AiContentReview] 无法解析 AI 响应，默认拒绝: {}", response);
            return AiReviewResult.reject("发送文章功能异常，请稍后重试");

        } catch (Exception e) {
            log.error("[AiContentReview] 解析 AI 响应失败: {}", e.getMessage());
            return AiReviewResult.pass();
        }
    }
}
