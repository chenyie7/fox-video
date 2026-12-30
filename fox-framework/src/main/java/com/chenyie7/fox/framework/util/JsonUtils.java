package com.chenyie7.fox.framework.util;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * JSON 工具：统一复用 Spring Boot 自动配置的 Jackson 3 {@link JsonMapper}。
 * <p>
 * 由 {@code JacksonConfig} 中的初始化 Bean 注入 {@link JsonMapper}，禁止业务代码自行创建
 * {@code ObjectMapper} / {@code JsonMapper}。在构造器、{@code @PostConstruct} 或 {@code @Bean}
 * 方法中调用本工具时，需添加 {@code @DependsOn(JsonUtils.INITIALIZER_BEAN_NAME)} 保证初始化顺序。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
public final class JsonUtils {

    /**
     * 初始化 Bean 名称。
     */
    public static final String INITIALIZER_BEAN_NAME = "jsonUtilsInitializer";

    private static final TypeReference<Map<String, Object>> MAP_TYPE =
            new TypeReference<Map<String, Object>>() {
            };

    private static volatile JsonMapper jsonMapper;

    private JsonUtils() {
    }

    /**
     * 绑定全局 {@link JsonMapper}，由 {@code JacksonConfig} 在容器启动时调用。
     */
    public static void init(JsonMapper mapper) {
        jsonMapper = Objects.requireNonNull(mapper, "jsonMapper must not be null");
    }

    /**
     * 对象序列化为 JSON 字符串。
     */
    public static String toJson(Object value) {
        return mapper().writeValueAsString(value);
    }

    /**
     * JSON 字符串反序列化为指定类型。
     */
    public static <T> T fromJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        return mapper().readValue(json, type);
    }

    /**
     * JSON 字符串反序列化为泛型类型。
     */
    public static <T> T fromJson(String json, TypeReference<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        return mapper().readValue(json, type);
    }

    /**
     * JSON 数组反序列化为元素为指定类型的列表。
     */
    public static <T> List<T> fromJsonList(String json, Class<T> elementType) {
        if (json == null || json.isBlank()) {
            return null;
        }
        JsonMapper mapper = mapper();
        return mapper.readValue(json,
                mapper.getTypeFactory().constructCollectionType(List.class, elementType));
    }

    /**
     * 对象转换为 {@code Map<String, Object>}。
     */
    public static Map<String, Object> toMap(Object value) {
        if (value == null) {
            return null;
        }
        return mapper().convertValue(value, MAP_TYPE);
    }

    /**
     * 解析 JSON 树。
     */
    public static JsonNode readTree(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        return mapper().readTree(json);
    }

    /**
     * 对象类型转换。
     */
    public static <T> T convert(Object value, Class<T> type) {
        if (value == null) {
            return null;
        }
        return mapper().convertValue(value, type);
    }

    /**
     * 对象泛型类型转换。
     */
    public static <T> T convert(Object value, TypeReference<T> type) {
        if (value == null) {
            return null;
        }
        return mapper().convertValue(value, type);
    }

    private static JsonMapper mapper() {
        JsonMapper current = jsonMapper;
        if (current == null) {
            throw new IllegalStateException(
                    "JsonUtils is not initialized, check that JacksonConfig is loaded");
        }
        return current;
    }
}
