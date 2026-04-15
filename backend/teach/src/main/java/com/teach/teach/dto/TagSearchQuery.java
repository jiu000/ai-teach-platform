package com.teach.teach.dto;

import java.io.Serializable;

/**
 * 标签搜索对象
 */
public record TagSearchQuery(
        String keyword,
        Integer limit
) implements Serializable {}