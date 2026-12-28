package com.chenyie7.fox.service.video.config;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 视频模块配置。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
@ConfigurationProperties(prefix = "fox.video")
public class VideoProperties {

    /**
     * 播放地址预签名有效期，默认 2 小时
     */
    private Duration playUrlExpire = Duration.ofHours(2);
}
