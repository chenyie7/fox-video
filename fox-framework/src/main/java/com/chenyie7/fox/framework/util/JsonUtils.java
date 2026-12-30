package com.chenyie7.fox.framework.util;

import com.google.common.annotations.VisibleForTesting;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
     * 重置全局 {@link JsonMapper}，仅用于测试隔离，生产代码请勿调用。
     */
    @VisibleForTesting
    public static void reset() {
        jsonMapper = null;
    }

    /**
     * 对象序列化为 JSON 字符串。
     */
    public static String toJson(Object value) {
        return mapper().writeValueAsString(value);
    }

    /**
     * JSON 字符串反序列化为指定类型；输入为 {@code null} 或空白时，集合/Map 类型返回与目标类型匹配的可变空集合，其余类型返回 {@code null}。
     */
    public static <T> T fromJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return emptyValueOrNull(type);
        }
        return mapper().readValue(json, type);
    }

    /**
     * JSON 字符串反序列化为泛型类型；输入为 {@code null} 或空白时，集合/Map 类型返回与目标类型匹配的可变空集合，其余类型返回 {@code null}。
     */
    public static <T> T fromJson(String json, TypeReference<T> type) {
        if (json == null || json.isBlank()) {
            return emptyValueOrNull(type == null ? null : type.getType());
        }
        return mapper().readValue(json, type);
    }

    /**
     * JSON 数组反序列化为元素为指定类型的列表；输入为 {@code null} 或空白时返回空的可变 {@link ArrayList}。
     */
    public static <T> List<T> fromJsonList(String json, Class<T> elementType) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        JsonMapper mapper = mapper();
        return mapper.readValue(json,
                mapper.getTypeFactory().constructCollectionType(List.class, elementType));
    }

    /**
     * 对象转换为 {@code Map<String, Object>}；输入为 {@code null} 时返回空的可变 {@link HashMap}。
     */
    public static Map<String, Object> toMap(Object value) {
        if (value == null) {
            return new HashMap<>();
        }
        return mapper().convertValue(value, MAP_TYPE);
    }

    /**
     * 解析 JSON 树；输入为 {@code null} 或空白时返回 {@code null}。
     */
    public static JsonNode readTree(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        return mapper().readTree(json);
    }

    /**
     * 对象类型转换；输入为 {@code null} 时，集合/Map 类型返回与目标类型匹配的可变空集合，其余类型返回 {@code null}。
     */
    public static <T> T convert(Object value, Class<T> type) {
        if (value == null) {
            return emptyValueOrNull(type);
        }
        return mapper().convertValue(value, type);
    }

    /**
     * 对象泛型类型转换；输入为 {@code null} 时，集合/Map 类型返回与目标类型匹配的可变空集合，其余类型返回 {@code null}。
     */
    public static <T> T convert(Object value, TypeReference<T> type) {
        if (value == null) {
            return emptyValueOrNull(type == null ? null : type.getType());
        }
        return mapper().convertValue(value, type);
    }

    /**
     * 按目标类型返回可变的空集合/空 Map：
     * {@code Collection}/{@code List} 返回 {@link ArrayList}，{@code Set} 返回 {@link HashSet}，{@code Map} 返回 {@link HashMap}；
     * 其他具体集合/Map 实现尝试通过无参构造实例化，无法实例化时返回 {@code null}；非集合/Map 类型返回 {@code null}。
     */
    @SuppressWarnings("unchecked")
    private static <T> T emptyValueOrNull(Type type) {
        Class<?> rawClass = rawClass(type);
        if (rawClass == null) {
            return null;
        }
        if (rawClass == List.class || rawClass == Collection.class) {
            return (T) new ArrayList<>();
        }
        if (rawClass == Set.class) {
            return (T) new HashSet<>();
        }
        if (rawClass == Map.class) {
            return (T) new HashMap<>();
        }
        if (Collection.class.isAssignableFrom(rawClass) || Map.class.isAssignableFrom(rawClass)) {
            return (T) instantiateEmpty(rawClass);
        }
        return null;
    }

    private static Object instantiateEmpty(Class<?> rawClass) {
        try {
            Constructor<?> constructor = rawClass.getConstructor();
            return constructor.newInstance();
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    private static Class<?> rawClass(Type type) {
        if (type instanceof Class<?>) {
            return (Class<?>) type;
        }
        if (type instanceof ParameterizedType) {
            Type rawType = ((ParameterizedType) type).getRawType();
            if (rawType instanceof Class<?>) {
                return (Class<?>) rawType;
            }
        }
        return null;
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
