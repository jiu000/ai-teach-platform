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
}
