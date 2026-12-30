package com.chenyie7.fox.service.interaction.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.framework.util.RedisUtils;
import com.chenyie7.fox.service.interaction.cache.LikeCache;
import com.chenyie7.fox.service.interaction.constant.LikeTargetTypeEnum;
import com.chenyie7.fox.service.interaction.entity.Like;
import com.chenyie7.fox.service.interaction.entity.LikeCount;
import com.chenyie7.fox.service.interaction.mapper.LikeCountMapper;
import com.chenyie7.fox.service.interaction.mapper.LikeMapper;
import com.chenyie7.fox.service.interaction.service.LikeServiceImpl;
import com.chenyie7.fox.service.interaction.api.LikeTargetValidator;
import com.chenyie7.fox.service.interaction.api.LikeTargetValidatorRegistry;
import com.chenyie7.fox.service.interaction.vo.LikeStatusVO;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * 点赞 SQL、Redis Lua 脚本与事务集成测试，使用真实 PostgreSQL 与 Redis 容器。
 *
 * @author chenyie7
 * @since 2026-12-29
 */
@Testcontainers
@SpringBootTest(classes = LikeIntegrationTestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "mybatis-plus.mapper-locations=classpath*:/mapper/**/*.xml",
                "mybatis-plus.configuration.map-underscore-to-camel-case=true"
        })
class LikeIntegrationTest {

    private static final Long USER_ID = 900001L;

    private static final Long TARGET_ID = 1001L;

    private static final Long NOT_LIKEABLE_TARGET_ID = 999999L;

    private static final int VIDEO_TYPE_CODE = LikeTargetTypeEnum.VIDEO.getCode();

    private static final long COUNT_TTL_MIN_SECONDS = 30L * 60L;

    private static final long COUNT_TTL_MAX_SECONDS = 35L * 60L;

    private static final long USER_TTL_MIN_SECONDS = 24L * 60L * 60L;

    private static final long USER_TTL_MAX_SECONDS = 25L * 60L * 60L;

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:16"))
            .withDatabaseName("fox_like_test")
            .withUsername("fox")
            .withPassword("fox");

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(
            DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired
    private LikeMapper likeMapper;

    @Autowired
    private LikeCountMapper likeCountMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private JdbcTemplate jdbcTemplate;

    private LikeCache likeCache;

    private LikeServiceImpl likeService;

    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update("DELETE FROM fox_like");
        jdbcTemplate.update("DELETE FROM fox_like_count");
        redisTemplate.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });
        likeCache = new LikeCache(redisUtils);
        transactionTemplate = new TransactionTemplate(transactionManager);
        likeService = new LikeServiceImpl(likeMapper, likeCountMapper, likeCache,
                validatorRegistry(), snowflakeId());
    }

    @Test
    void shouldInsertLikeIdempotentlyAndAllowReLikeAfterLogicalDelete() {
        LocalDateTime now = LocalDateTime.now();
        assertEquals(1, likeMapper.insertIgnoreDuplicate(like(1L, USER_ID, TARGET_ID, now)));
        assertEquals(0, likeMapper.insertIgnoreDuplicate(like(2L, USER_ID, TARGET_ID, now)));
        assertEquals(List.of(TARGET_ID), likeMapper.selectTargetIdsByUser(USER_ID, VIDEO_TYPE_CODE));

        assertEquals(1, likeMapper.logicalDelete(USER_ID, VIDEO_TYPE_CODE, TARGET_ID, now));
        assertEquals(0, likeMapper.logicalDelete(USER_ID, VIDEO_TYPE_CODE, TARGET_ID, now));
        assertTrue(likeMapper.selectTargetIdsByUser(USER_ID, VIDEO_TYPE_CODE).isEmpty());

        assertEquals(1, likeMapper.insertIgnoreDuplicate(
                like(3L, USER_ID, TARGET_ID, now.plusSeconds(1))));
        assertEquals(List.of(TARGET_ID), likeMapper.selectTargetIdsByUser(USER_ID, VIDEO_TYPE_CODE));
        assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM fox_like", Integer.class));
    }

    @Test
    void shouldUpsertLikeCountAndNeverDecrementBelowZero() {
        LocalDateTime now = LocalDateTime.now();
        assertEquals(1, likeCountMapper.increment(likeCount(1L, TARGET_ID, now)));
        assertEquals(1, likeCountMapper.increment(likeCount(2L, TARGET_ID, now)));
        assertEquals(2L, likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, TARGET_ID));

        List<LikeCount> rows = likeCountMapper.selectByTargets(VIDEO_TYPE_CODE,
                Arrays.asList(TARGET_ID, 9999L));
        assertEquals(1, rows.size());
        assertEquals(TARGET_ID, rows.get(0).getTargetId());
        assertEquals(2L, rows.get(0).getLikeCount());
        assertNull(likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, 9999L));

        assertEquals(1, likeCountMapper.decrement(VIDEO_TYPE_CODE, TARGET_ID, now));
        assertEquals(1L, likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, TARGET_ID));
        assertEquals(1, likeCountMapper.decrement(VIDEO_TYPE_CODE, TARGET_ID, now));
        assertEquals(0L, likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, TARGET_ID));
        assertEquals(0, likeCountMapper.decrement(VIDEO_TYPE_CODE, TARGET_ID, now));
        assertEquals(0L, likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, TARGET_ID));
    }

    @Test
    void shouldUpdateCacheAfterCommitWhenLikeAndUnlikeCommit() {
        Long targetId = 2001L;
        LikeStatusVO before = likeService.status(USER_ID, LikeTargetTypeEnum.VIDEO, targetId);
        assertFalse(before.isLiked());
        assertEquals(0L, before.getLikeCount());
        assertEquals("0", redisTemplate.opsForValue().get(LikeCache.countKey(LikeTargetTypeEnum.VIDEO, targetId)));
        assertTrue(redisTemplate.opsForSet().isMember(
                LikeCache.userKey(USER_ID, LikeTargetTypeEnum.VIDEO), LikeCache.EMPTY_SENTINEL));

        LikeStatusVO liked = transactionTemplate.execute(
                status -> likeService.like(USER_ID, LikeTargetTypeEnum.VIDEO, targetId));
        assertTrue(liked.isLiked());
        assertEquals(1L, liked.getLikeCount());
        assertEquals("1", redisTemplate.opsForValue().get(LikeCache.countKey(LikeTargetTypeEnum.VIDEO, targetId)));
        assertTrue(redisTemplate.opsForSet().isMember(
                LikeCache.userKey(USER_ID, LikeTargetTypeEnum.VIDEO), String.valueOf(targetId)));
        assertEquals(1L, likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, targetId));

        LikeStatusVO duplicate = transactionTemplate.execute(
                status -> likeService.like(USER_ID, LikeTargetTypeEnum.VIDEO, targetId));
        assertTrue(duplicate.isLiked());
        assertEquals(1L, duplicate.getLikeCount());
        assertEquals(1L, likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, targetId));

        LikeStatusVO unliked = transactionTemplate.execute(
                status -> likeService.unlike(USER_ID, LikeTargetTypeEnum.VIDEO, targetId));
        assertFalse(unliked.isLiked());
        assertEquals(0L, unliked.getLikeCount());
        assertEquals("0", redisTemplate.opsForValue().get(LikeCache.countKey(LikeTargetTypeEnum.VIDEO, targetId)));
        assertFalse(redisTemplate.opsForSet().isMember(
                LikeCache.userKey(USER_ID, LikeTargetTypeEnum.VIDEO), String.valueOf(targetId)));
        assertEquals(0L, likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, targetId));

        LikeStatusVO unlikedAgain = transactionTemplate.execute(
                status -> likeService.unlike(USER_ID, LikeTargetTypeEnum.VIDEO, targetId));
        assertFalse(unlikedAgain.isLiked());
        assertEquals(0L, unlikedAgain.getLikeCount());
        assertEquals(0L, likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, targetId));
    }

    @Test
    void shouldNotUpdateCacheWhenLikeTransactionRollsBack() {
        Long targetId = 2002L;
        likeService.status(USER_ID, LikeTargetTypeEnum.VIDEO, targetId);
        assertEquals("0", redisTemplate.opsForValue().get(LikeCache.countKey(LikeTargetTypeEnum.VIDEO, targetId)));

        Boolean rolledBack = transactionTemplate.execute(status -> {
            LikeStatusVO result = likeService.like(USER_ID, LikeTargetTypeEnum.VIDEO, targetId);
            assertTrue(result.isLiked());
            assertEquals(1L, result.getLikeCount());
            assertEquals("0", redisTemplate.opsForValue()
                    .get(LikeCache.countKey(LikeTargetTypeEnum.VIDEO, targetId)));
            assertFalse(redisTemplate.opsForSet().isMember(
                    LikeCache.userKey(USER_ID, LikeTargetTypeEnum.VIDEO), String.valueOf(targetId)));
            status.setRollbackOnly();
            return Boolean.TRUE;
        });
        assertTrue(rolledBack);

        assertNull(likeCountMapper.selectLikeCount(VIDEO_TYPE_CODE, targetId));
        assertTrue(likeMapper.selectTargetIdsByUser(USER_ID, VIDEO_TYPE_CODE).isEmpty());
        assertEquals("0", redisTemplate.opsForValue().get(LikeCache.countKey(LikeTargetTypeEnum.VIDEO, targetId)));
        assertFalse(redisTemplate.opsForSet().isMember(
                LikeCache.userKey(USER_ID, LikeTargetTypeEnum.VIDEO), String.valueOf(targetId)));
        LikeStatusVO after = likeService.status(USER_ID, LikeTargetTypeEnum.VIDEO, targetId);
        assertFalse(after.isLiked());
        assertEquals(0L, after.getLikeCount());
    }

    @Test
    void shouldIncrementCountOnlyWhenCacheKeyExistsInRealRedis() {
        LikeTargetTypeEnum type = LikeTargetTypeEnum.VIDEO;
        Long targetId = 3001L;
        String key = LikeCache.countKey(type, targetId);

        likeCache.incrementCountIfPresent(type, targetId, 1L);
        assertNull(redisTemplate.opsForValue().get(key));

        likeCache.putCount(type, targetId, 5L);
        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        assertTrue(ttl != null && ttl >= COUNT_TTL_MIN_SECONDS && ttl <= COUNT_TTL_MAX_SECONDS);

        likeCache.incrementCountIfPresent(type, targetId, 1L);
        assertEquals("6", redisTemplate.opsForValue().get(key));
        likeCache.incrementCountIfPresent(type, targetId, -1L);
        assertEquals("5", redisTemplate.opsForValue().get(key));
    }

    @Test
    void shouldManageLikedSetWithRealRedisScripts() {
        LikeTargetTypeEnum type = LikeTargetTypeEnum.VIDEO;
        Long userId = 7001L;
        String key = LikeCache.userKey(userId, type);

        likeCache.addLiked(userId, type, 1L);
        assertFalse(Boolean.TRUE.equals(redisTemplate.hasKey(key)));
        assertTrue(likeCache.findLikedBatch(userId, type, List.of(1L, 2L)).isEmpty());

        likeCache.putLiked(userId, type, Collections.emptyList());
        assertTrue(redisTemplate.opsForSet().isMember(key, LikeCache.EMPTY_SENTINEL));
        Long emptySetTtl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        assertTrue(emptySetTtl != null
                && emptySetTtl >= USER_TTL_MIN_SECONDS && emptySetTtl <= USER_TTL_MAX_SECONDS);
        assertEquals(Boolean.FALSE, likeCache.findLiked(userId, type, 1L));
        Map<Long, Boolean> missingFlags = likeCache.findLikedBatch(userId, type, List.of(1L, 2L)).get();
        assertFalse(missingFlags.get(1L));
        assertFalse(missingFlags.get(2L));

        likeCache.addLiked(userId, type, 1L);
        assertEquals(Boolean.TRUE, likeCache.findLiked(userId, type, 1L));
        assertTrue(likeCache.findLikedBatch(userId, type, List.of(1L, 2L)).get().get(1L));
        likeCache.removeLiked(userId, type, 1L);
        assertEquals(Boolean.FALSE, likeCache.findLiked(userId, type, 1L));

        likeCache.putLiked(userId, type, Arrays.asList(10L, 20L));
        Set<String> members = redisTemplate.opsForSet().members(key);
        assertEquals(new HashSet<>(Arrays.asList("10", "20")), members);
        Long replacedSetTtl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        assertTrue(replacedSetTtl != null
                && replacedSetTtl >= USER_TTL_MIN_SECONDS && replacedSetTtl <= USER_TTL_MAX_SECONDS);
    }

    private LikeTargetValidatorRegistry validatorRegistry() {
        return new LikeTargetValidatorRegistry(Collections.singletonList(new LikeTargetValidator() {
            @Override
            public LikeTargetTypeEnum targetType() {
                return LikeTargetTypeEnum.VIDEO;
            }

            @Override
            public boolean isLikeable(Long targetId) {
                return targetId != null && targetId > 0 && !NOT_LIKEABLE_TARGET_ID.equals(targetId);
            }
        }));
    }

    private SnowflakeId snowflakeId() {
        SnowflakeId snowflakeId = mock(SnowflakeId.class);
        AtomicLong sequence = new AtomicLong(1000L);
        when(snowflakeId.generate()).thenAnswer(invocation -> sequence.incrementAndGet());
        return snowflakeId;
    }

    private Like like(Long id, Long userId, Long targetId, LocalDateTime now) {
        Like like = new Like();
        like.setId(id);
        like.setUserId(userId);
        like.setTargetType(VIDEO_TYPE_CODE);
        like.setTargetId(targetId);
        like.setCreateTime(now);
        like.setUpdateTime(now);
        return like;
    }

    private LikeCount likeCount(Long id, Long targetId, LocalDateTime now) {
        LikeCount likeCount = new LikeCount();
        likeCount.setId(id);
        likeCount.setTargetType(VIDEO_TYPE_CODE);
        likeCount.setTargetId(targetId);
        likeCount.setCreateTime(now);
        likeCount.setUpdateTime(now);
        return likeCount;
    }
}
