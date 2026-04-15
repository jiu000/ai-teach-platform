package com.teach.teach.dto;

/**
 * AI 审核结果
 * @param passed   是否通过审核
 * @param reason   不通过原因（通过时为 null）
 */
public record AiReviewResult(
        boolean passed,
        String reason
) {
    public static AiReviewResult pass() {
        return new AiReviewResult(true, null);
    }

    public static AiReviewResult reject(String reason) {
        return new AiReviewResult(false, reason);
    }
}
