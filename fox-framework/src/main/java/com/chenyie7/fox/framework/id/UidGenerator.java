package com.chenyie7.fox.framework.id;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.LongSupplier;
import me.ahoo.cosid.machine.ClockBackwardsSynchronizer;
import me.ahoo.cosid.machine.MachineId;
import me.ahoo.cosid.snowflake.ClockSyncSnowflakeId;
import me.ahoo.cosid.snowflake.MillisecondSnowflakeId;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 用户对外 uid 生成器：与 MyBatis-Plus 主键生成器相互独立的雪花参数
 * （1 位符号 + 40 位毫秒时间戳 + 10 位机器号 + 13 位序列号，epoch 为 2026-01-01 UTC+8），
 * 机器号复用 CosId 已通过 Redis 租约分配的机器号，序列号独立。
 */
@Component
public class UidGenerator {

    /**
     * 雪花起始时间：2026-01-01 00:00:00 UTC+8
     */
    public static final long EPOCH_MILLIS = LocalDate.of(2026, 1, 1)
            .atStartOfDay(ZoneOffset.ofHours(8))
            .toInstant()
            .toEpochMilli();

    /**
     * 时间戳位数
     */
    public static final int TIMESTAMP_BITS = 40;

    /**
     * 机器号位数
     */
    public static final int MACHINE_BITS = 10;

    /**
     * 序列号位数
     */
    public static final int SEQUENCE_BITS = 13;

    private final SnowflakeId snowflakeId;

    @Autowired
    public UidGenerator(MachineId machineId, ClockBackwardsSynchronizer clockBackwardsSynchronizer) {
        this(machineId.getMachineId(), clockBackwardsSynchronizer, System::currentTimeMillis);
    }

    /**
     * 供单元测试注入可控时钟。
     */
    UidGenerator(int machineId, ClockBackwardsSynchronizer clockBackwardsSynchronizer, LongSupplier clock) {
        MillisecondSnowflakeId base = new MillisecondSnowflakeId(
                EPOCH_MILLIS, TIMESTAMP_BITS, MACHINE_BITS, SEQUENCE_BITS, machineId) {
            @Override
            protected long getCurrentTime() {
                return clock.getAsLong();
            }
        };
        this.snowflakeId = new ClockSyncSnowflakeId(base, clockBackwardsSynchronizer);
    }

    /**
     * 生成对外 uid。
     */
    public long generate() {
        return snowflakeId.generate();
    }
}
