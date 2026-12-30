package com.chenyie7.fox.framework.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * JsonUtilsTest。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
class JsonUtilsTest {

    @BeforeEach
    void initJsonUtils() {
        JsonUtils.init(JsonMapper.builder().build());
    }

    @AfterEach
    void resetJsonUtils() {
        JsonUtils.reset();
    }

    @Test
    void shouldSerializeObjectToJson() {
        SampleValue value = new SampleValue(7L, "fox");

        String json = JsonUtils.toJson(value);

        assertEquals("{\"id\":7,\"name\":\"fox\"}", json);
    }

    @Test
    void shouldDeserializeJsonToClass() {
        SampleValue value = JsonUtils.fromJson("{\"id\":7,\"name\":\"fox\"}", SampleValue.class);

        assertEquals(7L, value.getId());
        assertEquals("fox", value.getName());
    }

    @Test
    void shouldDeserializeJsonToGenericType() {
        List<String> values = JsonUtils.fromJson("[\"a\",\"b\"]", new TypeReference<List<String>>() {
        });

        assertEquals(Arrays.asList("a", "b"), values);
    }

    @Test
    void shouldDeserializeJsonArrayToListWithElementType() {
        List<String> values = JsonUtils.fromJsonList("[\"a\",\"b\"]", String.class);

        assertEquals(Arrays.asList("a", "b"), values);
    }

    @Test
    void shouldConvertObjectToMap() {
        SampleValue value = new SampleValue(7L, "fox");

        Map<String, Object> map = JsonUtils.toMap(value);

        assertEquals(7L, ((Number) map.get("id")).longValue());
        assertEquals("fox", map.get("name"));
    }

    @Test
    void shouldReadJsonTree() {
        JsonNode node = JsonUtils.readTree("{\"id\":7,\"name\":\"fox\"}");

        assertEquals(7, node.get("id").asInt());
        assertEquals("fox", node.get("name").asString());
    }

    @Test
    void shouldConvertObjectToClassAndGenericType() {
        Map<String, Object> source = Map.of("id", 7, "name", "fox");

        SampleValue value = JsonUtils.convert(source, SampleValue.class);
        List<Long> numbers = JsonUtils.convert(List.of(1, 2), new TypeReference<List<Long>>() {
        });

        assertEquals(7L, value.getId());
        assertEquals("fox", value.getName());
        assertEquals(Arrays.asList(1L, 2L), numbers);
    }

    @Test
    void shouldReturnEmptyCollectionWhenInputIsNullOrBlank() {
        assertTrue(JsonUtils.toMap(null).isEmpty());
        assertTrue(JsonUtils.fromJson(null, new TypeReference<List<String>>() {
        }).isEmpty());
        assertTrue(JsonUtils.fromJson("  ", new TypeReference<List<String>>() {
        }).isEmpty());
        assertTrue(JsonUtils.fromJson(null, new TypeReference<Map<String, Object>>() {
        }).isEmpty());
        assertTrue(JsonUtils.fromJsonList(null, String.class).isEmpty());
        assertTrue(JsonUtils.fromJsonList("  ", String.class).isEmpty());
        assertTrue(JsonUtils.fromJson(null, List.class).isEmpty());
        assertTrue(JsonUtils.convert(null, new TypeReference<List<String>>() {
        }).isEmpty());
        assertTrue(JsonUtils.convert(null, new TypeReference<Map<String, Object>>() {
        }).isEmpty());
        assertTrue(JsonUtils.convert(null, List.class).isEmpty());
    }

    @Test
    void shouldReturnMatchingMutableEmptyCollectionTypesWhenInputIsNull() {
        Set<String> set = JsonUtils.fromJson(null, new TypeReference<Set<String>>() {
        });
        assertTrue(set instanceof HashSet);
        set.add("a");

        Collection<String> collection = JsonUtils.convert(null, new TypeReference<Collection<String>>() {
        });
        assertTrue(collection instanceof ArrayList);
        collection.add("a");

        ArrayList<String> arrayList = JsonUtils.fromJson(null, new TypeReference<ArrayList<String>>() {
        });
        assertTrue(arrayList.isEmpty());
        arrayList.add("a");

        HashMap<String, Object> hashMap = JsonUtils.convert(null, new TypeReference<HashMap<String, Object>>() {
        });
        assertTrue(hashMap.isEmpty());
        hashMap.put("key", "value");

        HashSet<String> hashSet = JsonUtils.convert(null, new TypeReference<HashSet<String>>() {
        });
        assertTrue(hashSet.isEmpty());
        hashSet.add("a");

        assertTrue(JsonUtils.fromJson(null, Set.class) instanceof Set);
        assertTrue(JsonUtils.fromJson(null, Collection.class) instanceof List);
        assertTrue(JsonUtils.convert(null, ArrayList.class) instanceof ArrayList);
        assertTrue(JsonUtils.convert(null, HashMap.class) instanceof HashMap);

        List<String> emptyList = JsonUtils.fromJsonList(null, String.class);
        emptyList.add("a");
        Map<String, Object> emptyMap = JsonUtils.toMap(null);
        emptyMap.put("key", "value");
    }

    @Test
    void shouldReturnNullWhenSingleValueInputIsNullOrBlank() {
        assertNull(JsonUtils.fromJson(null, SampleValue.class));
        assertNull(JsonUtils.fromJson("  ", SampleValue.class));
        assertNull(JsonUtils.fromJson(null, new TypeReference<SampleValue>() {
        }));
        assertNull(JsonUtils.readTree(null));
        assertNull(JsonUtils.readTree("  "));
        assertNull(JsonUtils.convert(null, String.class));
        assertNull(JsonUtils.convert(null, new TypeReference<SampleValue>() {
        }));
    }

    @Test
    void shouldThrowWhenJsonInvalid() {
        assertThrows(RuntimeException.class, () -> JsonUtils.fromJson("{invalid", SampleValue.class));
    }

    static class SampleValue {

        private long id;

        private String name;

        SampleValue() {
        }

        SampleValue(long id, String name) {
            this.id = id;
            this.name = name;
        }

        public long getId() {
            return id;
        }

        public void setId(long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
