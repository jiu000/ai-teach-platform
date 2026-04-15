package com.teach.teach.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public class JsonUtil {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    static {
        // 1. 注册 JavaTimeModule 以支持 LocalDateTime/LocalDate 等 JSR310 类型
        objectMapper.registerModule(new JavaTimeModule());

        // 2. 序列化设置：禁止将日期序列化为时间戳（保留 ISO-8601 格式，如 2024-01-29T10:00:00）
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // 3. 反序列化设置：忽略 JSON 中存在但 Java 对象中不存在的未知属性，防止报错
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    /**
     * 将对象序列化为 JSON 字符串
     * @param obj 任意 Java 对象
     * @return JSON 字符串，失败返回 null
     */
    public static String toJSONString(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("JSON 序列化失败: {}", obj.getClass().getName(), e);
            return null;
        }
    }

    /**
     * 将 JSON 字符串转换为指定类型的 Java 对象
     * @param json JSON 字符串
     * @param clazz 目标类对象
     * @return 转换后的对象，失败返回 null
     */
    public static <T> T parseObject(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("JSON 反序列化失败, 目标类型: {}", clazz.getName(), e);
            return null;
        }
    }

    /**
     * 将 JSON 字符串转换为指定泛型类型的 List 集合
     * 解决了 Jackson 默认将 List 元素反序列化为 LinkedHashMap 的问题
     *
     * @param json JSON 字符串
     * @param clazz List 中元素的类对象
     * @return 转换后的 List 集合，失败返回 null
     */
    public static <T> List<T> parseList(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            // 构建 List<T> 的完整类型引用
            JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, clazz);
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("JSON 反序列化 List 失败, 元素类型: {}", clazz.getName(), e);
            return null;
        }
    }

    /**
     * 将 JSON 字符串转换为带泛型参数的 Java 对象
     * 例如：parseParametricObject(json, Page.class, ArticleVO.class) → Page<ArticleVO>
     *
     * @param json JSON 字符串
     * @param parametricClass 外层类（如 Page）
     * @param elementClass 泛型参数类（如 ArticleVO）
     * @return 转换后的对象，失败返回 null
     */
    public static <T> T parseParametricObject(String json, Class<?> parametricClass, Class<?> elementClass) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            JavaType type = objectMapper.getTypeFactory()
                    .constructParametricType(parametricClass, elementClass);
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("JSON 反序列化参数化类型失败, 外层类型: {}, 元素类型: {}",
                    parametricClass.getName(), elementClass.getName(), e);
            return null;
        }
    }
}
