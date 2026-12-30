package com.chenyie7.fox.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.framework.util.JsonUtils;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import tools.jackson.databind.json.JsonMapper;

/**
 * JacksonConfigTest。
 *
 * @author chenyie7
 * @since 2026-12-26
 */
class JacksonConfigTest {

    @AfterEach
    void resetJsonUtils() {
        JsonUtils.reset();
    }

    @Test
    void shouldSerializeBoxedLongAsStringAndKeepPrimitiveLongAsNumber() {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        JsonMapper mapper = builder.build();

        String mapJson = mapper.writeValueAsString(Map.of(
                "id", 927309179838791681L,
                "ids", List.of(1L, 2L)));
        LongFields fields = new LongFields(927309179838791681L, 3L, List.of(1L, 2L));
        String beanJson = mapper.writeValueAsString(fields);

        assertTrue(mapJson.contains("\"id\":\"927309179838791681\""));
        assertTrue(mapJson.contains("\"ids\":[\"1\",\"2\"]"));
        assertTrue(beanJson.contains("\"id\":\"927309179838791681\""));
        assertTrue(beanJson.contains("\"count\":3"));
        assertFalse(beanJson.contains("\"count\":\"3\""));
        assertTrue(beanJson.contains("\"ids\":[\"1\",\"2\"]"));
    }

    @Test
    void shouldInitializeJsonUtilsWithBootJsonMapperWhenContextStarts() {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        JsonMapper mapper = builder.build();
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(JsonMapper.class, () -> mapper);
        context.register(JacksonConfig.class);
        context.refresh();
        try {
            assertTrue(context.containsBean(JsonUtils.INITIALIZER_BEAN_NAME));
            assertEquals("{\"id\":\"5\"}", JsonUtils.toJson(Map.of("id", 5L)));
        } finally {
            context.close();
        }
    }

    static class LongFields {

        private final Long id;

        private final long count;

        private final List<Long> ids;

        LongFields(Long id, long count, List<Long> ids) {
            this.id = id;
            this.count = count;
            this.ids = ids;
        }

        public Long getId() {
            return id;
        }

        public long getCount() {
            return count;
        }

        public List<Long> getIds() {
            return ids;
        }
    }
}
