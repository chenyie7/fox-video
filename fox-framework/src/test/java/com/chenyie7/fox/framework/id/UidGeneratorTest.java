package com.chenyie7.fox.framework.id;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;
import me.ahoo.cosid.machine.ClockBackwardsSynchronizer;
import me.ahoo.cosid.machine.MachineId;
import me.ahoo.cosid.snowflake.MillisecondSnowflakeId;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * {@link UidGenerator} 单元测试。
 */
class UidGeneratorTest {

    private static final int MACHINE_ID = 7;

    private static final long FIXED_MILLIS = UidGenerator.EPOCH_MILLIS + 5000L;

    @Test
    void shouldUseDocumentedLayoutAndEpoch() {
        assertEquals(1767196800000L, UidGenerator.EPOCH_MILLIS);
        assertEquals(40, UidGenerator.TIMESTAMP_BITS);
        assertEquals(10, UidGenerator.MACHINE_BITS);
        assertEquals(13, UidGenerator.SEQUENCE_BITS);
    }

    @Test
    void shouldEncodeTimestampMachineAndIndependentSequenceWhenGenerating() {
        AtomicLong clock = new AtomicLong(FIXED_MILLIS);
        UidGenerator generator = newControllableClockGenerator(clock);

        long first = generator.generate();
        long second = generator.generate();

        assertTrue(first > 0L);
        assertEquals(5000L, first >>> (UidGenerator.MACHINE_BITS + UidGenerator.SEQUENCE_BITS));
        assertEquals(MACHINE_ID, (int) ((first >>> UidGenerator.SEQUENCE_BITS) & 0x3FFL));
        assertEquals(5000L, second >>> (UidGenerator.MACHINE_BITS + UidGenerator.SEQUENCE_BITS));
        assertNotEquals(first, second);
        assertTrue(second > first);
    }

    @Test
    void shouldGenerateDifferentValueFromPrimaryKeyGeneratorInSameMillisecond() {
        AtomicLong clock = new AtomicLong(FIXED_MILLIS);
        UidGenerator uidGenerator = newControllableClockGenerator(clock);
        MillisecondSnowflakeId primaryKeyGenerator = new MillisecondSnowflakeId(MACHINE_ID) {
            @Override
            protected long getCurrentTime() {
                return clock.get();
            }
        };

        long uid = uidGenerator.generate();
        long primaryKey = primaryKeyGenerator.generate();

        assertNotEquals(primaryKey, uid);
    }

    @Test
    void shouldUseSharedMachineIdWhenConstructedFromCosIdBeans() {
        UidGenerator generator = new UidGenerator(new MachineId(12), ClockBackwardsSynchronizer.DEFAULT);

        long uid = generator.generate();

        assertTrue(uid > 0L);
        assertEquals(12, (int) ((uid >>> UidGenerator.SEQUENCE_BITS) & 0x3FFL));
        long timestampDelta = uid >>> (UidGenerator.MACHINE_BITS + UidGenerator.SEQUENCE_BITS);
        assertTrue(timestampDelta >= 0L);
    }

    @Test
    void shouldCreateBeanThroughSpringConstructorInjection() {
        new ApplicationContextRunner()
                .withUserConfiguration(UidGenerator.class)
                .withBean(MachineId.class, () -> new MachineId(MACHINE_ID))
                .withBean(ClockBackwardsSynchronizer.class, () -> ClockBackwardsSynchronizer.DEFAULT)
                .run(context -> {
                    assertTrue(context.getStartupFailure() == null,
                            () -> "启动失败: " + context.getStartupFailure());
                    assertEquals(1, context.getBeansOfType(UidGenerator.class).size());
                    long uid = context.getBean(UidGenerator.class).generate();
                    assertTrue(uid > 0L);
                    assertEquals(MACHINE_ID, (int) ((uid >>> UidGenerator.SEQUENCE_BITS) & 0x3FFL));
                });
    }

    private UidGenerator newControllableClockGenerator(AtomicLong clock) {
        return new UidGenerator(new MachineId(MACHINE_ID), ClockBackwardsSynchronizer.DEFAULT) {
            @Override
            protected long currentTimeMillis() {
                return clock.get();
            }
        };
    }
}
