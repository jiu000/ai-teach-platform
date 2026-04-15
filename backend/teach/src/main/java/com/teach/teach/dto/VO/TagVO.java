package com.teach.teach.dto.VO;

import java.io.Serializable;

/**
 * 标签展示对象
 */
public record TagVO(
        String tagName,
        Integer count,
        Double weight // 用于标签云权重计算
) implements Serializable {}
