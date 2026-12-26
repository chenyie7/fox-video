package com.chenyie7.fox.service.interaction.coin.service;

import java.time.LocalDate;
import org.springframework.stereotype.Component;

/**
 * 投币功能日期来源，便于单元测试固定自然日。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Component
public class CoinDateProvider {

    /**
     * 当前自然日。
     *
     * @return 当天日期
     */
    public LocalDate today() {
        return LocalDate.now();
    }
}
