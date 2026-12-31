package com.chenyie7.fox.service.config.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.framework.concurrent.FoxTaskScheduler;
import com.chenyie7.fox.framework.util.RedisUtils;
import com.chenyie7.fox.service.config.cache.SystemConfigCache;
import com.chenyie7.fox.service.config.dto.SystemConfigUpdateRequest;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.config.service.SystemConfigService;
import com.chenyie7.fox.service.config.vo.SystemConfigVO;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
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
 * 系统配置 SQL、行锁、事务提交后清缓存与缓存降级的集成测试，使用真实 PostgreSQL 与 Redis 容器。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Testcontainers
@SpringBootTest(classes = SystemConfigIntegrationTestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "mybatis-plus.mapper-locations=classpath*:/mapper/**/*.xml",
                "mybatis-plus.configuration.map-underscore-to-camel-case=true",
                "fox.config.cache.evict-retry-delay-millis=0"
        })
class SystemConfigIntegrationTest {

    private static final String REGISTER_BONUS_KEY = "coin.register.bonus";

    private static final String MIN_AMOUNT_KEY = "coin.give.min-amount";

    private static final String MAX_AMOUNT_KEY = "coin.give.max-amount";

    private static final String MAX_PER_TARGET_KEY = "coin.give.max-coins-per-target";

    private static final String TAG_MAX_COUNT_KEY = "video.tag.max-count";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:16"))
            .withDatabaseName("fox_config_test")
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
    private SystemConfigService systemConfigService;

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private FoxTaskScheduler taskScheduler;

    private JdbcTemplate jdbcTemplate;

    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate = new JdbcTemplate(dataSource);
        transactionTemplate = new TransactionTemplate(transactionManager);
        for (SystemConfigKeyEnum key : SystemConfigKeyEnum.values()) {
            jdbcTemplate.update("UPDATE sys_config SET config_value = ?, is_deleted = false, update_time = now() "
                    + "WHERE config_key = ?", key.getDefaultValue(), key.getKey());
            redisUtils.delete(SystemConfigCache.key(key.getKey()));
        }
        redisTemplate.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });
    }

    @Test
    void shouldReadSeededDefaultsAndBackfillCache() {
        int maxAmount = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);
        BigDecimal registerBonus = systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_REGISTER_BONUS);

        assertEquals(2, maxAmount);
        assertEquals(0, new BigDecimal("10.0").compareTo(registerBonus));
        assertEquals("2", redisUtils.get(SystemConfigCache.key(MAX_AMOUNT_KEY), String.class));
        assertEquals("10.0", redisUtils.get(SystemConfigCache.key(REGISTER_BONUS_KEY), String.class));
    }

    @Test
    void shouldUpdateConfigPersistDbUpdateTimeAndEvictCache() {
        assertEquals(5, systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT));
        assertEquals("5", redisUtils.get(SystemConfigCache.key(TAG_MAX_COUNT_KEY), String.class));

        SystemConfigVO vo = systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6"));

        assertEquals("6", vo.getConfigValue());
        assertNotNull(vo.getUpdateTime());
        LocalDateTime dbUpdateTime = jdbcTemplate.queryForObject(
                "SELECT update_time FROM sys_config WHERE config_key = ?", LocalDateTime.class, TAG_MAX_COUNT_KEY);
        assertEquals(dbUpdateTime, vo.getUpdateTime());
        assertEquals("6", jdbcTemplate.queryForObject(
                "SELECT config_value FROM sys_config WHERE config_key = ?", String.class, TAG_MAX_COUNT_KEY));
        assertNull(redisUtils.get(SystemConfigCache.key(TAG_MAX_COUNT_KEY), String.class));
        assertEquals(6, systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT));
        assertEquals("6", redisUtils.get(SystemConfigCache.key(TAG_MAX_COUNT_KEY), String.class));
    }

    @Test
    void shouldLockCrossGroupAndAllowSubsequentValidUpdate() {
        systemConfigService.update(updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET, "5"));
        systemConfigService.update(updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "3"));

        assertEquals(3, systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT));
        assertEquals("3", redisUtils.get(SystemConfigCache.key(MAX_AMOUNT_KEY), String.class));
        assertEquals("5", jdbcTemplate.queryForObject(
                "SELECT config_value FROM sys_config WHERE config_key = ?", String.class, MAX_PER_TARGET_KEY));
    }

    @Test
    void shouldRejectCrossFieldViolationWithoutChangingDbOrCache() {
        assertEquals(1, systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT));

        BizException ex = assertThrows(BizException.class, () -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT, "3")));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        assertEquals("1", jdbcTemplate.queryForObject(
                "SELECT config_value FROM sys_config WHERE config_key = ?", String.class, MIN_AMOUNT_KEY));
        assertEquals("1", redisUtils.get(SystemConfigCache.key(MIN_AMOUNT_KEY), String.class));
    }

    @Test
    void shouldKeepCrossFieldConstraintWhenConcurrentUpdatesRace() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger badRequestCount = new AtomicInteger();
        AtomicReference<Exception> unexpected = new AtomicReference<>();

        taskScheduler.execute(() -> runConcurrentUpdate(start, done, successCount, badRequestCount, unexpected,
                SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT, "2"));
        taskScheduler.execute(() -> runConcurrentUpdate(start, done, successCount, badRequestCount, unexpected,
                SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "1"));
        start.countDown();
        assertTrue(done.await(10, TimeUnit.SECONDS), "并发更新未在限定时间内完成");

        assertNull(unexpected.get());
        assertEquals(1, successCount.get());
        assertEquals(1, badRequestCount.get());
        int min = Integer.parseInt(jdbcTemplate.queryForObject(
                "SELECT config_value FROM sys_config WHERE config_key = ?", String.class, MIN_AMOUNT_KEY));
        int max = Integer.parseInt(jdbcTemplate.queryForObject(
                "SELECT config_value FROM sys_config WHERE config_key = ?", String.class, MAX_AMOUNT_KEY));
        assertTrue(min <= max, "min=" + min + ", max=" + max);
    }

    @Test
    void shouldNotEvictCacheWhenOuterTransactionRollsBack() {
        assertEquals(5, systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT));
        assertEquals("5", redisUtils.get(SystemConfigCache.key(TAG_MAX_COUNT_KEY), String.class));

        transactionTemplate.executeWithoutResult(status -> {
            systemConfigService.update(updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "7"));
            status.setRollbackOnly();
        });

        assertEquals("5", jdbcTemplate.queryForObject(
                "SELECT config_value FROM sys_config WHERE config_key = ?", String.class, TAG_MAX_COUNT_KEY));
        assertEquals("5", redisUtils.get(SystemConfigCache.key(TAG_MAX_COUNT_KEY), String.class));
        assertEquals(5, systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT));
    }

    @Test
    void shouldFallbackToDefaultAndEvictDirtyCacheWhenDbRowDisabled() {
        redisUtils.set(SystemConfigCache.key(TAG_MAX_COUNT_KEY), "bad", Duration.ofMinutes(5));
        jdbcTemplate.update("UPDATE sys_config SET is_deleted = true WHERE config_key = ?", TAG_MAX_COUNT_KEY);

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(5, value);
        assertNull(redisUtils.get(SystemConfigCache.key(TAG_MAX_COUNT_KEY), String.class));
    }

    @Test
    void shouldFallbackEntireCoinGiveGroupWhenDbGroupInconsistent() {
        jdbcTemplate.update("UPDATE sys_config SET config_value = '3' WHERE config_key = ?", MIN_AMOUNT_KEY);
        jdbcTemplate.update("UPDATE sys_config SET is_deleted = true WHERE config_key = ?", MAX_AMOUNT_KEY);

        assertEquals(1, systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT));
        assertEquals(2, systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT));
    }

    @Test
    void shouldFallbackToDefaultWhenDbValueInvalid() {
        jdbcTemplate.update("UPDATE sys_config SET config_value = 'abc' WHERE config_key = ?", TAG_MAX_COUNT_KEY);

        assertEquals(5, systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT));
        assertNull(redisUtils.get(SystemConfigCache.key(TAG_MAX_COUNT_KEY), String.class));
    }

    private void runConcurrentUpdate(CountDownLatch start, CountDownLatch done, AtomicInteger successCount,
                                     AtomicInteger badRequestCount, AtomicReference<Exception> unexpected,
                                     SystemConfigKeyEnum key, String value) {
        try {
            if (!start.await(10, TimeUnit.SECONDS)) {
                unexpected.compareAndSet(null, new IllegalStateException("等待并发起点超时"));
                return;
            }
            systemConfigService.update(updateRequest(key, value));
            successCount.incrementAndGet();
        } catch (BizException ex) {
            if (CommonErrorCodeEnum.BAD_REQUEST.getCode().equals(ex.getCode())) {
                badRequestCount.incrementAndGet();
            } else {
                unexpected.compareAndSet(null, ex);
            }
        } catch (Exception ex) {
            unexpected.compareAndSet(null, ex);
        } finally {
            done.countDown();
        }
    }

    private static SystemConfigUpdateRequest updateRequest(SystemConfigKeyEnum key, String value) {
        SystemConfigUpdateRequest request = new SystemConfigUpdateRequest();
        request.setConfigKey(key);
        request.setConfigValue(value);
        return request;
    }
}
