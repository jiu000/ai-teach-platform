package com.teach.teach.service;

import com.teach.teach.dto.AiReviewResult;

public interface AiContentReviewService {
    /**
     * 审核文章内容
     * @param title   文章标题
     * @param content 文章内容
     * @return 审核结果
     */
    AiReviewResult reviewArticle(String title, String content);

    /**
     * 审核练习题内容
     * @param title   题目标题
     * @param content 题目内容
     * @param answer  参考答案
     * @return 审核结果
     */
    AiReviewResult reviewQuestion(String title, String content, String answer);
}
